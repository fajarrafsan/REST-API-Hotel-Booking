package com.room_service.room.service.room_image;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.room_service.common.FileValidator;
import com.room_service.common.ImageHashUtil;
import com.room_service.exception.BadRequestException;
import com.room_service.exception.ImageStorageException;
import com.room_service.exception.ResourceNotFoundException;
import com.room_service.redis.RoomRedisService;
import com.room_service.room.dto.room_image.RoomImageResponse;
import com.room_service.room.dto.room_image.UpdateRoomImageRequest;
import com.room_service.room.mapper.RoomImageMapper;
import com.room_service.room.model.room.Room;
import com.room_service.room.model.room.RoomStatus;
import com.room_service.room.model.room_image.RoomImage;
import com.room_service.room.repository.RoomImageRepository;
import com.room_service.room.repository.RoomRepository;
import com.room_service.room.service.CloudinaryService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RoomImageServiceImpl implements RoomImageService {

    private static final int MAX_IMAGE_COUNT = 10;

    private static final String SHARED_FOLDER = "roomly/shared";

    private final RoomRepository roomRepository;
    private final RoomImageRepository roomImageRepository;
    private final RoomImageMapper roomImageMapper;  

    private final CloudinaryService cloudinaryService;
    private final FileValidator fileValidator;

    private final RoomRedisService roomRedisService;

    @Override
    @Transactional
    public List<RoomImageResponse> uploadImages(Long roomId, List<MultipartFile> files, List<String> altTexts) {
        Room room = getValidRoom(roomId);

        fileValidator.validateImages(files, MAX_IMAGE_COUNT);
        validateImageQuota(roomId, files.size());

        log.info("[RoomImageService] Starting upload process for {} file(s) on room ID: {}", files.size(), roomId);

        boolean hasPrimary = roomImageRepository.findByRoom_IdAndIsPrimaryTrue(roomId).isPresent();
        long currentCount = roomImageRepository.countByRoom_Id(roomId);

        List<UploadResult> uploadResults = uploadToCloudinary(files, roomId);

        return saveRoomImagesTransactional(room, uploadResults, altTexts, hasPrimary, currentCount, roomId);
    }

    private List<UploadResult> uploadToCloudinary(List<MultipartFile> files, Long roomId) {
        List<UploadResult> results = new ArrayList<>();
        Map<String, UploadResult> uploadedByHash = new HashMap<>();

        for (int i = 0; i < files.size(); i++) {
            MultipartFile file = files.get(i);

            try {
                byte[] fileBytes = file.getBytes();
                String fileHash = ImageHashUtil.computeSha256(fileBytes);

                String imageUrl;
                String publicId;
                boolean fromCache = true;

                // 1) Duplikat dalam 1 batch request -> pakai hasil yang sama (tanpa upload ulang)
                UploadResult batchDuplicate = uploadedByHash.get(fileHash);
                if (batchDuplicate != null) {
                    log.info("[RoomImageService] Duplicate within batch for hash: {}. Reusing same Cloudinary asset.",
                            fileHash);
                    imageUrl = batchDuplicate.imageUrl();
                    publicId = batchDuplicate.publicId();
                } else {
                    // 2) Dedup global lintas room -> reuse asset yang sudah ada di DB
                    Optional<RoomImage> existing = roomImageRepository.findFirstByFileHash(fileHash);
                    if (existing.isPresent()) {
                        log.info("[RoomImageService] Global duplicate found for hash: {}. Reusing Cloudinary asset.",
                                fileHash);
                        imageUrl = existing.get().getImageUrl();
                        publicId = existing.get().getPublicId();
                    } else {
                        // 3) Asset baru -> upload dengan public_id deterministik (folder + hash)
                        log.info("[RoomImageService] Uploading new file to Cloudinary shared namespace for room ID: {}",
                                roomId);
                        Map<String, String> uploadResult = cloudinaryService.uploadImage(fileBytes, SHARED_FOLDER,
                                fileHash);
                        imageUrl = uploadResult.get("secure_url");
                        publicId = uploadResult.get("public_id");
                        fromCache = false;
                    }
                }

                UploadResult result = new UploadResult(imageUrl, publicId, fileHash, fromCache);
                uploadedByHash.put(fileHash, result);
                results.add(result);

            } catch (IOException e) {
                log.error("[RoomImageService] IO error during upload for room ID: {}", roomId, e);
                rollbackCloudinaryUploads(results);
                throw new ImageStorageException("Failed to read uploaded file: " + e.getMessage());
            } catch (RuntimeException e) {
                log.error("[RoomImageService] Unexpected error during upload for room ID: {}", roomId, e);
                rollbackCloudinaryUploads(results);
                throw new ImageStorageException("Failed to upload room images: " + e.getMessage());
            }
        }

        return results;
    }

    @Transactional
    protected List<RoomImageResponse> saveRoomImagesTransactional(
            Room room, List<UploadResult> uploadResults, List<String> altTexts,
            boolean hasPrimary, long currentCount, Long roomId) {

        log.info("[RoomImageService] Starting transactional DB save for {} uploaded image(s) for room ID: {}",
                uploadResults.size(), roomId);

        List<RoomImageResponse> responses = new ArrayList<>();
        List<String> newPublicIds = new ArrayList<>();

        try {
            for (int i = 0; i < uploadResults.size(); i++) {
                UploadResult result = uploadResults.get(i);
                String altText = (altTexts != null && i < altTexts.size()) ? altTexts.get(i) : null;

                currentCount++;
                boolean isPrimary = !hasPrimary && responses.isEmpty();

                RoomImage saved = saveRoomImage(
                        room,
                        result.imageUrl(),
                        result.publicId(),
                        altText,
                        (int) currentCount,
                        isPrimary,
                        result.fileHash());

                responses.add(roomImageMapper.toResponse(saved));

                if (!result.fromCache()) {
                    newPublicIds.add(result.publicId());
                }
            }

            log.info("[RoomImageService] Successfully saved {} image(s) to DB and evicted Redis cache for room ID: {}",
                    responses.size(), roomId);

            roomRedisService.deleteRoomImages(roomId);

            return responses;

        } catch (RuntimeException e) {
            log.error(
                    "[RoomImageService] DB error during save for room ID: {}. Rolling back {} Cloudinary asset(s).",
                    roomId, newPublicIds.size(), e);
            rollbackNewPublicIds(newPublicIds);
            throw e;
        }
    }

    private void rollbackCloudinaryUploads(List<UploadResult> results) {
        List<String> publicIds = results.stream()
                .filter(r -> !r.fromCache())
                .map(UploadResult::publicId)
                .toList();

        rollbackNewPublicIds(publicIds);
    }

    private void rollbackNewPublicIds(List<String> publicIds) {
        if (publicIds == null || publicIds.isEmpty()) {
            return;
        }

        log.warn("[RoomImageService] Executing Cloudinary rollback for {} newly uploaded image(s)", publicIds.size());

        for (String publicId : publicIds) {
            if (roomImageRepository.countByPublicId(publicId) == 0) {
                cloudinaryService.deleteImageSafe(publicId);
            } else {
                log.info("[RoomImageService] Skipping rollback for '{}' because it is already referenced", publicId);
            }
        }
    }

    private record UploadResult(String imageUrl, String publicId, String fileHash, boolean fromCache) {
    }

    @Override
    public List<RoomImageResponse> getImagesByRoomId(Long roomId) {
        log.info("[RoomImageService] Fetching all images for room ID: {}", roomId);
        getValidRoom(roomId);

        Optional<List<RoomImageResponse>> cached = roomRedisService.getRoomImages(roomId);
        if (cached.isPresent()) {
            log.info("[RoomImageService] Returning {} cached image(s) for room ID: {}",
                    cached.get().size(), roomId);
            return cached.get();
        }

        List<RoomImageResponse> responses = roomImageRepository.findByRoom_IdOrderByDisplayOrderAsc(roomId).stream()
                .map(roomImageMapper::toResponse)
                .toList();

        roomRedisService.cacheRoomImages(roomId, responses);

        log.info("[RoomImageService] Retrieved {} image(s) for room ID: {}", responses.size(), roomId);
        return responses;
    }

    @Override
    @Transactional
    public RoomImageResponse updateImage(Long imageId, UpdateRoomImageRequest request) {
        log.info("[RoomImageService] Starting update for image ID: {}", imageId);
        RoomImage image = getImageOrThrow(imageId);

        if (request.getAltText() != null) {
            image.setAltText(request.getAltText());
        }
        if (request.getDisplayOrder() != null) {
            image.setDisplayOrder(request.getDisplayOrder());
        }

        if (Boolean.TRUE.equals(request.getIsPrimary())) {
            log.info("[RoomImageService] Setting image ID: {} as new PRIMARY for room ID: {}", imageId,
                    image.getRoom().getId());
            removeExistingPrimary(image.getRoom().getId());
            image.setIsPrimary(true);
        } else if (Boolean.FALSE.equals(request.getIsPrimary())) {
            image.setIsPrimary(false);
        }

        RoomImage saved = roomImageRepository.save(image);
        ensurePrimaryExists(image.getRoom().getId());

        roomRedisService.deleteRoomImages(image.getRoom().getId());

        log.info("[RoomImageService] Successfully updated image ID: {}", imageId);
        return roomImageMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public RoomImageResponse setPrimaryImage(Long imageId) {
        log.info("[RoomImageService] Request to set image ID: {} as primary", imageId);

        RoomImage selected = getImageOrThrow(imageId);
        Long roomId = selected.getRoom().getId();

        removeExistingPrimary(roomId);

        selected.setIsPrimary(true);
        RoomImage saved = roomImageRepository.save(selected);

        roomRedisService.deleteRoomImages(roomId);

        log.info("[RoomImageService] Successfully set image ID: {} as primary for room ID: {}", imageId, roomId);
        return roomImageMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public void deleteImage(Long imageId) {
        log.info("[RoomImageService] Request to delete image ID: {}", imageId);

        RoomImage image = getImageOrThrow(imageId);
        Long roomId = image.getRoom().getId();
        boolean wasPrimary = Boolean.TRUE.equals(image.getIsPrimary());
        String publicId = image.getPublicId();

        // Destroy asset Cloudinary HANYA jika ini referensi terakhir
        // (count dihitung SEBELUM baris ini dihapus, jadi > 1 = masih dipakai room lain).
        boolean isLastReference = publicId != null && !publicId.isBlank()
                && roomImageRepository.countByPublicId(publicId) <= 1;

        if (isLastReference) {
            log.info("[RoomImageService] Last reference for publicId '{}'. Destroying Cloudinary asset.", publicId);
            cloudinaryService.deleteImageSafe(publicId);
        } else if (publicId != null && !publicId.isBlank()) {
            log.info("[RoomImageService] publicId '{}' is still referenced by other room(s). Keeping Cloudinary asset.",
                    publicId);
        }

        roomImageRepository.delete(image);

        roomRedisService.deleteRoomImages(roomId);

        if (wasPrimary) {
            log.info(
                    "[RoomImageService] Primary image deleted for room ID: {}. Triggering auto-promote for new primary image.",
                    roomId);
            ensurePrimaryExists(roomId);
        }

        log.info("[RoomImageService] Successfully deleted image ID: {} for room ID: {}", imageId, roomId);
    }
    
    // ===================================================================================
    // PRIVATE HELPER METHODS (Murni Logika Bisnis & Database)
    // ===================================================================================

    private Room getValidRoom(Long roomId) {
        if (roomId == null) {
            log.warn("[RoomService] Validation failed: Room ID is null");
            throw new BadRequestException("Room id must not be null");
        }

        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> {
                    log.warn("[RoomService] Validation failed: Room not found with ID: {}", roomId);
                    return new ResourceNotFoundException("Room not found with id: " + roomId);
                });

        if (room.getStatus() == RoomStatus.DELETED) {
            log.warn("[RoomService] Validation failed: Room ID {} status is DELETED", roomId);
            throw new ResourceNotFoundException("Room not found with id: " + roomId);
        }

        return room;
    }

    private RoomImage getImageOrThrow(Long imageId) {
        return roomImageRepository.findById(imageId)
                .orElseThrow(() -> {
                    log.warn("[RoomImageService] Validation failed: Room image not found with ID: {}", imageId);
                    return new ResourceNotFoundException("Room image not found with id: " + imageId);
                });
    }

    private void validateImageQuota(Long roomId, int incomingCount) {
        long currentCount = roomImageRepository.countByRoom_Id(roomId);
        if (currentCount + incomingCount > MAX_IMAGE_COUNT) {
            log.warn("[RoomImageService] Quota exceeded for room ID: {}. Current: {}, Incoming: {}, Max Allowed: {}",
                    roomId, currentCount, incomingCount, MAX_IMAGE_COUNT);
            throw new BadRequestException("Maximum " + MAX_IMAGE_COUNT + " images are allowed per room");
        }
    }

    private RoomImage saveRoomImage(Room room, String secureUrl, String publicId, String altText, int order,
            boolean isPrimary, String fileHash) {
        log.info("[RoomImageService] Building and saving RoomImage entity for room ID: {}, order: {}", room.getId(),
                order);
        RoomImage image = RoomImage.builder()
                .room(room)
                .imageUrl(secureUrl)
                .publicId(publicId)
                .altText(altText)
                .displayOrder(order)
                .isPrimary(isPrimary)
                .fileHash(fileHash)
                .build();
        return roomImageRepository.save(image);
    }

    private void removeExistingPrimary(Long roomId) {
        Optional<RoomImage> currentPrimary = roomImageRepository.findByRoom_IdAndIsPrimaryTrue(roomId);

        if (currentPrimary.isPresent()) {
            RoomImage img = currentPrimary.get();
            log.info("[RoomImageService] Demoting primary image ID: {} for room ID: {}", img.getId(), roomId);
            img.setIsPrimary(false);
            roomImageRepository.save(img);
        }
    }

    private void ensurePrimaryExists(Long roomId) {
        List<RoomImage> images = roomImageRepository.findByRoom_IdOrderByDisplayOrderAsc(roomId);
        boolean hasPrimary = images.stream().anyMatch(img -> Boolean.TRUE.equals(img.getIsPrimary()));

        if (!hasPrimary && !images.isEmpty()) {
            RoomImage first = images.get(0);
            log.info(
                    "[RoomImageService] No primary image found for room ID: {}. Auto-promoting image ID: {} as new primary.",
                    roomId, first.getId());
            first.setIsPrimary(true);
            roomImageRepository.save(first);
        }
    }
}