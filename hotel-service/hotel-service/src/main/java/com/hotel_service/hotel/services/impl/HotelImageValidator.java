package com.hotel_service.hotel.services.impl;

import java.util.List;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import com.hotel_service.exception.BadRequestException;
import com.hotel_service.exception.InvalidFileException;
import com.hotel_service.exception.ResourceNotFoundException;
import com.hotel_service.hotel.repository.HotelRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class HotelImageValidator {

    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;
    private static final int MAX_IMAGE_COUNT = 10;

    private final HotelRepository hotelRepository;

    public void validateHotelExists(Long hotelId) {
        if (hotelId == null) {
            log.error("[HotelImageValidator] Hotel ID is null");
            throw new BadRequestException("Hotel id must not be null");
        }
        if (!hotelRepository.existsById(hotelId)) {
            log.warn("[HotelImageValidator] Validation failed: Hotel ID {} does not exist", hotelId);
            throw new ResourceNotFoundException("Hotel not found with id: " + hotelId);
        }
    }

    public void validateFilesAndLimits(List<MultipartFile> files, List<String> altTexts, long currentCount) {
        if (files == null || files.isEmpty()) {
            log.warn("[HotelImageValidator] Validation failed: File list is empty");
            throw new InvalidFileException("At least one image is required");
        }
        if (currentCount + files.size() > MAX_IMAGE_COUNT) {
            log.warn("[HotelImageValidator] Validation failed: Max count exceeded. Current={}, Requested={}", 
                    currentCount, files.size());
            throw new BadRequestException("Maximum 10 images are allowed per hotel");
        }
        if (altTexts != null && altTexts.size() > files.size()) {
            log.warn("[HotelImageValidator] Validation failed: Alt texts size ({}) exceeds files size ({})", 
                    altTexts.size(), files.size());
            throw new BadRequestException("Number of alt texts cannot exceed number of images");
        }
        for (MultipartFile file : files) {
            validateSingleFile(file);
        }
    }

    private void validateSingleFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            log.warn("[HotelImageValidator] Validation failed: File is empty or null");
            throw new InvalidFileException("File cannot be empty");
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            log.warn("[HotelImageValidator] Validation failed: Invalid media type {}", contentType);
            throw new InvalidFileException("Only image files are allowed");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            log.warn("[HotelImageValidator] Validation failed: File size {} exceeds limit", file.getSize());
            throw new InvalidFileException("Image size must not exceed 5 MB");
        }
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || originalFilename.isBlank()) {
            log.warn("[HotelImageValidator] Validation failed: File name is blank");
            throw new InvalidFileException("File name is invalid");
        }
    }
}