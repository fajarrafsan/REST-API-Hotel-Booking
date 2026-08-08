package com.hotel_service.hotel.services;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class CloudinaryService {

    private final Cloudinary cloudinary;

    public Map<?, ?> uploadImage(byte[] fileBytes, String folderPath) throws IOException {
        log.debug("[CloudinaryService] Executing upload to folder: {}", folderPath);
        return cloudinary.uploader().upload(fileBytes, ObjectUtils.asMap("folder", folderPath));
    }

    public void deleteImage(String publicId) {
        if (publicId == null || publicId.isBlank()) {
            log.warn("[CloudinaryService] Skip deletion: publicId is null or empty");
            return;
        }
        try {
            cloudinary.uploader().destroy(publicId, ObjectUtils.emptyMap());
            log.info("[CloudinaryService] Successfully deleted physical file from Cloudinary: {}", publicId);
        } catch (IOException e) {
            log.warn("[CloudinaryService] Failed to delete file from Cloudinary {}: {}", publicId, e.getMessage());
        }
    }

    public void rollbackImages(List<String> publicIds) {
        if (publicIds == null || publicIds.isEmpty()) {
            return;
        }
        log.info("[CloudinaryService] Starting rollback of {} newly uploaded image(s) from Cloudinary", publicIds.size());
        for (String publicId : publicIds) {
            deleteImage(publicId);
            log.debug("[CloudinaryService] Rolled back Cloudinary image: {}", publicId);
        }
    }
}