package com.hotel_service.hotel.controllers;

import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.hotel_service.common.ApiResponse;
import com.hotel_service.common.ResponseFactory;
import com.hotel_service.hotel.dto.request.UpdateHotelImageRequest;
import com.hotel_service.hotel.dto.response.HotelImageResponse;
import com.hotel_service.hotel.services.inter.HotelImageService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/admin/hotels")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class HotelImageController {

    private final HotelImageService hotelImageService;

    @PostMapping(value = "/{hotelId}/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<List<HotelImageResponse>>> uploadImages(
            @PathVariable Long hotelId,
            @RequestParam("files") List<MultipartFile> files,
            @RequestParam(value = "altTexts", required = false) List<String> altTexts) {

        int fileCount = files != null ? files.size() : 0;
        log.info("[HotelImageController] Request to upload {} images for hotel ID: {}", fileCount, hotelId);

        List<HotelImageResponse> response = hotelImageService.uploadImages(hotelId, files, altTexts);

        log.info("[HotelImageController] Successfully uploaded {} images for hotel ID: {}", response.size(), hotelId);
        return ResponseFactory.created("Hotel images uploaded successfully", response);
    }

    @GetMapping("/{hotelId}/images")
    public ResponseEntity<ApiResponse<List<HotelImageResponse>>> getImages(
            @PathVariable Long hotelId) {

        log.info("[HotelImageController] Request to fetch all images for hotel ID: {}", hotelId);

        List<HotelImageResponse> response = hotelImageService.getImagesByHotelId(hotelId);

        log.info("[HotelImageController] Successfully retrieved {} images for hotel ID: {}", response.size(), hotelId);
        return ResponseFactory.ok("Hotel images retrieved successfully", response);
    }

    @PatchMapping("/images/{imageId}")
    public ResponseEntity<ApiResponse<HotelImageResponse>> updateImage(
            @PathVariable Long imageId,
            @RequestBody UpdateHotelImageRequest request) {

        log.info("[HotelImageController] Request to update image ID: {}", imageId);

        HotelImageResponse response = hotelImageService.updateImage(imageId, request);

        log.info("[HotelImageController] Successfully updated image ID: {}", imageId);
        return ResponseFactory.ok("Hotel image updated successfully", response);
    }

    @PatchMapping("/images/{imageId}/primary")
    public ResponseEntity<ApiResponse<HotelImageResponse>> setPrimary(
            @PathVariable Long imageId) {

        log.info("[HotelImageController] Request to set image ID: {} as primary", imageId);

        HotelImageResponse response = hotelImageService.setPrimaryImage(imageId);

        log.info("[HotelImageController] Successfully set image ID: {} as primary for hotel ID: {}", imageId,
                response.getHotelId());
        return ResponseFactory.ok("Primary image updated successfully", response);
    }

    @DeleteMapping("/images/{imageId}")
    public ResponseEntity<Void> deleteImage(
            @PathVariable Long imageId) {

        log.info("[HotelImageController] Request to delete image ID: {}", imageId);

        hotelImageService.deleteImage(imageId);

        log.info("[HotelImageController] Successfully deleted image ID: {} from system", imageId);
        return ResponseFactory.noContent();
    }
}
