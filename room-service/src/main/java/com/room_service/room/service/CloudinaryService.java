package com.room_service.room.service;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class CloudinaryService {

    private final Cloudinary cloudinary;

    public Map<String, String> uploadImage(MultipartFile file, String folder) throws Exception {
        return uploadImage(file.getBytes(), folder);
    }

    public Map<String, String> uploadImage(byte[] fileBytes, String folder) throws IOException {
        return upload(fileBytes, ObjectUtils.asMap("folder", folder), "folder: " + folder);
    }

    public Map<String, String> uploadImage(byte[] fileBytes, String folder, String publicId) throws IOException {
        String fullPublicId = folder + "/" + publicId;
        return upload(fileBytes, ObjectUtils.asMap("public_id", fullPublicId), "public_id: " + fullPublicId);
    }

    private Map<String, String> upload(byte[] fileBytes, Map<?, ?> params, String description) throws IOException {
        log.info("[CloudinaryService] Uploading image ({} bytes) to {}", fileBytes.length, description);

        try {
            Map<?, ?> uploadResult = cloudinary.uploader().upload(fileBytes, params);

            String secureUrl = (String) uploadResult.get("secure_url");
            String publicId = (String) uploadResult.get("public_id");

            log.info("[CloudinaryService] Successfully uploaded image to Cloudinary. Public ID: {}", publicId);

            return Map.of(
                    "secure_url", secureUrl,
                    "public_id", publicId
            );
        } catch (IOException e) {
            log.error("[CloudinaryService] Failed to upload image to {}. Error: {}", description, e.getMessage());
            throw e;
        }
    }

    public void deleteImageSafe(String publicId) {
        if (publicId == null || publicId.isBlank()) {
            log.info("[CloudinaryService] Skip deletion, publicId is empty");
            return;
        }

        try {
            cloudinary.uploader().destroy(publicId, ObjectUtils.emptyMap());
            log.info("[CloudinaryService] Deleted image from Cloudinary: {}", publicId);
        } catch (Exception e) {
            log.warn("[CloudinaryService] Failed to delete file from Cloudinary: {}. Error: {}", publicId, e.getMessage());
        }
    }

    public void rollbackImages(List<String> publicIds) {
        if (publicIds == null || publicIds.isEmpty()) {
            return;
        }

        log.warn("[CloudinaryService] Initiating rollback for {} image(s) from Cloudinary", publicIds.size());

        for (String publicId : publicIds) {
            deleteImageSafe(publicId);
        }

        log.info("[CloudinaryService] Completed rollback process for images");
    }
}
