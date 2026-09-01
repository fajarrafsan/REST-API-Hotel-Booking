package com.hotel_service.hotel.services.impl;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.hotel_service.common.util.ImageHashUtil;
import com.hotel_service.exception.ImageStorageException;
import com.hotel_service.exception.ResourceNotFoundException;
import com.hotel_service.hotel.dto.request.UpdateHotelImageRequest;
import com.hotel_service.hotel.dto.response.HotelImageResponse;
import com.hotel_service.hotel.mapper.HotelImageMapper;
import com.hotel_service.hotel.models.Hotel;
import com.hotel_service.hotel.models.HotelImage;
import com.hotel_service.hotel.repository.HotelImageRepository;
import com.hotel_service.hotel.repository.HotelRepository;
import com.hotel_service.hotel.services.CloudinaryService;
import com.hotel_service.hotel.services.inter.HotelImageService;
import com.hotel_service.redis.HotelRedisService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true) 
public class HotelImageServiceImpl implements HotelImageService {

    private final HotelImageRepository hotelImageRepository;
    private final HotelImageMapper hotelImageMapper;
    private final HotelRepository hotelRepository;

    private final CloudinaryService cloudinaryService;
    private final HotelImageValidator validator;
    private final HotelRedisService hotelRedisService;

    private record UploadedMetadata(String imageUrl, String publicId) {}

    @Override
    @Transactional 
    public List<HotelImageResponse> uploadImages(Long hotelId, List<MultipartFile> files, List<String> altTexts) {
        if (files == null || files.isEmpty()) {
            log.warn("[HotelImageService] No files provided for upload for hotel ID: {}", hotelId);
            return new ArrayList<>();
        }

        log.info("[HotelImageService] Starting upload of {} image(s) for hotel ID: {}", files.size(), hotelId);

        validator.validateHotelExists(hotelId);
        Hotel hotel = hotelRepository.findById(hotelId)
                .orElseThrow(() -> new ResourceNotFoundException("Hotel not found with id: " + hotelId));
        long currentCount = hotelImageRepository.countByHotelId(hotelId);
        validator.validateFilesAndLimits(files, altTexts, currentCount);

        boolean hasPrimary = hotelImageRepository.findByHotelIdAndIsPrimaryTrue(hotelId).isPresent();

        log.debug("[HotelImageService] Initial state for hotel ID {}: currentImageCount={}, hasPrimary={}",
                hotelId, currentCount, hasPrimary);

        List<HotelImageResponse> responses = new ArrayList<>();
        List<String> newlyUploadedPublicIds = new ArrayList<>();
        Map<String, HotelImageResponse> hashToResponseThisRequest = new HashMap<>();

        try {
            for (int i = 0; i < files.size(); i++) {
                MultipartFile file = files.get(i);
                String originalFilename = file.getOriginalFilename();
                String altText = getAltTextSafely(altTexts, i);

                log.debug("[HotelImageService] Processing file {}/{} ({}) for hotel ID: {}",
                        (i + 1), files.size(), originalFilename, hotelId);

                byte[] fileBytes = file.getBytes();
                String fileHash = ImageHashUtil.computeSha256(fileBytes);

                log.debug("[HotelImageService] Computed hash for {}: {}", originalFilename, fileHash);

                UploadedMetadata metadata = resolveImageMetadata(
                        hotelId, fileBytes, fileHash, hashToResponseThisRequest, newlyUploadedPublicIds);

                currentCount++;
                boolean isPrimary = !hasPrimary && responses.isEmpty();

                HotelImage image = HotelImage.builder()
                        .hotel(hotel)
                        .imageUrl(metadata.imageUrl())
                        .publicId(metadata.publicId())
                        .fileHash(fileHash)
                        .altText(altText)
                        .displayOrder((int) currentCount)
                        .isPrimary(isPrimary)
                        .build();

                HotelImage saved = hotelImageRepository.save(image);
                HotelImageResponse response = hotelImageMapper.toResponse(saved);

                responses.add(response);
                hashToResponseThisRequest.put(fileHash, response);

                log.debug("[HotelImageService] Saved metadata to DB for hotel ID: {}. Display Order: {}, Primary: {}",
                        hotelId, currentCount, isPrimary);
            }

            hotelRedisService.deleteHotelImages(hotelId);
            if (!hasPrimary && !responses.isEmpty()) {
                syncHotelThumbnail(hotel, responses.get(0).getImageUrl());
            }

            log.info("[HotelImageService] Successfully completed upload of {} image(s) to hotel ID: {}",
                    responses.size(), hotelId);
            return responses;

        } catch (IOException | RuntimeException e) {
            log.error("[HotelImageService] Upload failed for hotel ID: {}. Rolling back {} newly uploaded files.",
                    hotelId, newlyUploadedPublicIds.size(), e);
            cloudinaryService.rollbackImages(newlyUploadedPublicIds);
            throw new ImageStorageException("Failed to upload image: " + e.getMessage());
        }
    }

    @Override
    public List<HotelImageResponse> getImagesByHotelId(Long hotelId) {
        log.info("[HotelImageService] Fetching all images for hotel ID: {}", hotelId);
        validator.validateHotelExists(hotelId);

        return hotelRedisService.getHotelImages(hotelId)
                .orElseGet(() -> {
                    log.info("[HotelImageService] Cache MISS for hotel images, hotel ID: {}. Querying DB...", hotelId);
                    List<HotelImage> images = hotelImageRepository.findByHotelIdOrderByDisplayOrderAsc(hotelId);

                    List<HotelImageResponse> responses = images.stream()
                            .map(hotelImageMapper::toResponse)
                            .toList();

                    hotelRedisService.cacheHotelImages(hotelId, responses);
                    log.info("[HotelImageService] Cached {} images for hotel ID: {}", responses.size(), hotelId);
                    return responses;
                });
    }

    @Override
    @Transactional 
    public HotelImageResponse updateImage(Long imageId, UpdateHotelImageRequest request) {
        log.info("[HotelImageService] Processing update request for image ID: {}", imageId);

        // Menggunakan helper findHotelImageById terpusat
        HotelImage image = findHotelImageById(imageId);

        if (request.getAltText() != null) {
            log.debug("[HotelImageService] Updating altText for image ID: {}", imageId);
            image.setAltText(request.getAltText());
        }
        if (request.getDisplayOrder() != null) {
            swapDisplayOrderIfNeeded(image, request.getDisplayOrder());
        }
        if (request.getIsPrimary() != null) {
            updatePrimaryStatus(image, request.getIsPrimary());
        }

        HotelImage saved = hotelImageRepository.save(image);
        hotelRedisService.deleteHotelImages(image.getHotel().getId());
        if (Boolean.TRUE.equals(saved.getIsPrimary())) {
            syncHotelThumbnail(saved.getHotel(), saved.getImageUrl());
        }

        log.info("[HotelImageService] Successfully updated metadata for image ID: {}", imageId);
        return hotelImageMapper.toResponse(saved);
    }

    @Override
    @Transactional // Akses menulis khusus untuk proses pengaturan gambar utama
    public HotelImageResponse setPrimaryImage(Long imageId) {
        log.info("[HotelImageService] Attempting to set image ID: {} as primary", imageId);

        // Menggunakan helper findHotelImageById terpusat
        HotelImage selected = findHotelImageById(imageId);

        updatePrimaryStatus(selected, true);
        HotelImage saved = hotelImageRepository.save(selected);

        hotelRedisService.deleteHotelImages(selected.getHotel().getId());
        syncHotelThumbnail(saved.getHotel(), saved.getImageUrl());

        log.info("[HotelImageService] Successfully set image ID: {} as primary for hotel ID: {}", imageId, selected.getHotel().getId());
        return hotelImageMapper.toResponse(saved);
    }

    @Override
    @Transactional // Akses menulis khusus untuk proses penghapusan data
    public void deleteImage(Long imageId) {
        log.info("[HotelImageService] Attempting to delete hotel image ID: {}", imageId);

        // Menggunakan helper findHotelImageById terpusat
        HotelImage image = findHotelImageById(imageId);

        Long hotelId = image.getHotel().getId();
        String publicId = image.getPublicId();
        boolean wasPrimary = Boolean.TRUE.equals(image.getIsPrimary());

        long usageCount = (publicId != null && !publicId.isBlank()) ? hotelImageRepository.countByPublicId(publicId) : 0;

        hotelImageRepository.delete(image);
        hotelRedisService.deleteHotelImages(hotelId);

        log.info("[HotelImageService] Successfully deleted image ID: {} from database", imageId);

        if (publicId != null && !publicId.isBlank() && usageCount <= 1) {
            cloudinaryService.deleteImage(publicId);
        } else if (publicId != null && !publicId.isBlank()) {
            log.info("[HotelImageService] Skipped Cloudinary deletion. publicId {} still referenced by other record(s)", publicId);
        }

        if (wasPrimary) {
            reassignNewPrimaryImage(hotelId);
        }

        log.info("[HotelImageService] Image deletion process fully completed for ID: {}", imageId);
    }

    // ==========================================
    // PRIVATE HELPER METHODS
    // ==========================================

    private HotelImage findHotelImageById(Long imageId) {
        if (imageId == null) {
            log.error("[HotelImageService] Action failed: imageId is null");
            throw new IllegalArgumentException("Hotel image id must not be null");
        }
        return hotelImageRepository.findById(imageId)
                .orElseThrow(() -> {
                    log.warn("[HotelImageService] Hotel image search failed. ID {} not found", imageId);
                    return new ResourceNotFoundException("Hotel image not found with id: " + imageId);
                });
    }

    private String getAltTextSafely(List<String> altTexts, int index) {
        if (altTexts == null || index >= altTexts.size()) {
            return null;
        }
        String text = altTexts.get(index);
        return (text == null || text.isBlank()) ? null : text;
    }

    private UploadedMetadata resolveImageMetadata(
            Long hotelId,
            byte[] fileBytes,
            String fileHash,
            Map<String, HotelImageResponse> hashToResponseThisRequest,
            List<String> newlyUploadedPublicIds) throws IOException {

        if (hashToResponseThisRequest.containsKey(fileHash)) {
            log.info("[HotelImageService] Duplicate within request detected for hash: {}. Reusing Cloudinary asset.", fileHash);
            HotelImageResponse existing = hashToResponseThisRequest.get(fileHash);
            return new UploadedMetadata(existing.getImageUrl(), existing.getPublicId());
        }

        Optional<HotelImage> existingInDb = hotelImageRepository.findFirstByHotelIdAndFileHash(hotelId, fileHash);
        if (existingInDb.isPresent()) {
            log.info("[HotelImageService] Duplicate found in DB for hotel ID {} hash: {}. Reusing Cloudinary asset.", hotelId, fileHash);
            HotelImage existing = existingInDb.get();
            return new UploadedMetadata(existing.getImageUrl(), existing.getPublicId());
        }

        log.debug("[HotelImageService] Uploading new file to Cloudinary for hotel ID: {}", hotelId);
        Map<?, ?> uploadResult = cloudinaryService.uploadImage(fileBytes, "roomly/hotels/" + hotelId);
        String imageUrl = (String) uploadResult.get("secure_url");
        String publicId = (String) uploadResult.get("public_id");
        newlyUploadedPublicIds.add(publicId);

        log.debug("[HotelImageService] Successfully uploaded to Cloudinary: public_id={}", publicId);
        return new UploadedMetadata(imageUrl, publicId);
    }

    private void swapDisplayOrderIfNeeded(HotelImage image, Integer newOrder) {
        Integer oldOrder = image.getDisplayOrder();
        if (newOrder.equals(oldOrder))
            return;

        log.debug("[HotelImageService] Updating displayOrder for image ID: {} from {} to {}", image.getId(), oldOrder, newOrder);

        hotelImageRepository.findByHotelIdAndDisplayOrder(image.getHotel().getId(), newOrder)
                .ifPresent(conflictingImage -> {
                    conflictingImage.setDisplayOrder(oldOrder);
                    hotelImageRepository.save(conflictingImage);
                    log.info("[HotelImageService] Swapped image ID: {} to displayOrder: {}", conflictingImage.getId(), oldOrder);
                });

        image.setDisplayOrder(newOrder);
    }

    private void updatePrimaryStatus(HotelImage image, boolean shouldBePrimary) {
        if (!shouldBePrimary) {
            if (Boolean.TRUE.equals(image.getIsPrimary())) {
                log.warn("[HotelImageService] Refused to unset primary image for ID: {}", image.getId());
                throw new IllegalArgumentException("Cannot unset the primary image directly. Please set another image as primary.");
            }
            log.debug("[HotelImageService] Updating isPrimary status for image ID: {} to false", image.getId());
            image.setIsPrimary(false);
            return;
        }

        log.info("[HotelImageService] Setting image ID: {} as primary for hotel ID: {}. Resetting other images.", image.getId(), image.getHotel().getId());

        List<HotelImage> images = Objects.requireNonNull(
                hotelImageRepository.findByHotelIdOrderByDisplayOrderAsc(image.getHotel().getId()),
                "Hotel images list must not be null");

        log.debug("[HotelImageService] Found {} images for hotel ID: {}. Updating primary flags...", images.size(), image.getHotel().getId());

        for (HotelImage img : images) {
            boolean isCurrentTarget = img.getId().equals(image.getId());
            img.setIsPrimary(isCurrentTarget);
            log.debug("[HotelImageService] Image ID: {} primary status updated to: {}", img.getId(), isCurrentTarget);
        }

        hotelImageRepository.saveAll(images);
        log.debug("[HotelImageService] Successfully saved new primary status for {} images of hotel ID: {}", images.size(), image.getHotel().getId());
        image.setIsPrimary(true);
    }

    private void reassignNewPrimaryImage(Long hotelId) {
        List<HotelImage> remainingImages = hotelImageRepository.findByHotelIdOrderByDisplayOrderAsc(hotelId);
        if (!remainingImages.isEmpty()) {
            HotelImage firstImage = remainingImages.get(0);
            firstImage.setIsPrimary(true);
            hotelImageRepository.save(firstImage);
            syncHotelThumbnail(firstImage.getHotel(), firstImage.getImageUrl());
            log.info("[HotelImageService] Automatically set image ID: {} as the new primary for hotel ID: {}", firstImage.getId(), hotelId);
        } else {
            hotelRepository.findById(hotelId).ifPresent(hotel -> syncHotelThumbnail(hotel, null));
        }
    }

    private void syncHotelThumbnail(Hotel hotel, String imageUrl) {
        hotel.setThumbnailUrl(imageUrl);
        hotelRepository.save(hotel);
        hotelRedisService.deleteHotelById(hotel.getId());
        hotelRedisService.deleteHotelSearchCache();
    }
}
