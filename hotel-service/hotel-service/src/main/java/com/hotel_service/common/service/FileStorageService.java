package com.hotel_service.common.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileStorageService {

    @Value("${app.storage.upload-dir:uploads}")
    private String uploadDir;

    public String saveHotelImage(Long hotelId, MultipartFile file) {
        try {
            if (file.isEmpty()) {
                throw new IllegalArgumentException("File is empty");
            }

            String originalFilename = file.getOriginalFilename();
            String extension = getExtension(originalFilename);

            String fileName = UUID.randomUUID() + extension;

            Path folder = Paths.get(uploadDir, "hotels", String.valueOf(hotelId));
            Files.createDirectories(folder);

            Path targetPath = folder.resolve(fileName);
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

            return "/uploads/hotels/" + hotelId + "/" + fileName;

        } catch (IOException e) {
            throw new RuntimeException("Failed to store file", e);
        }
    }

    public void deleteByRelativePath(String relativePath) {
        try {
            String cleanPath = relativePath.startsWith("/")
                    ? relativePath.substring(1)
                    : relativePath;

            Path path = Paths.get(cleanPath);

            if (Files.exists(path)) {
                Files.delete(path);
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to delete file", e);
        }
    }

    private String getExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf("."));
    }

}
