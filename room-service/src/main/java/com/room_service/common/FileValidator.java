package com.room_service.common;

import java.util.List;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import com.room_service.exception.BadRequestException;

@Component
public class FileValidator {
    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024; // 5 MB

    public void validateImages(List<MultipartFile> files, int maxFilesAllowed) {
        if (files == null || files.isEmpty()) {
            throw new BadRequestException("At least one image is required");
        }

        if (files.size() > maxFilesAllowed) {
            throw new BadRequestException("Maximum " + maxFilesAllowed + " images are allowed per upload");
        }

        for (MultipartFile file : files) {
            validateSingleImage(file);
        }
    }

    public void validateSingleImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("File cannot be empty");
        }

        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new BadRequestException("Only image files are allowed");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BadRequestException("Image size must not exceed 5 MB");
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || originalFilename.isBlank()) {
            throw new BadRequestException("File name is invalid");
        }
    }
}
