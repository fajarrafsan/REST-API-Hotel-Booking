package com.hotel_service.hotel.services.inter;

import java.util.List;

import org.springframework.web.multipart.MultipartFile;

import com.hotel_service.hotel.dto.request.UpdateHotelImageRequest;
import com.hotel_service.hotel.dto.response.HotelImageResponse;

public interface HotelImageService {

    List<HotelImageResponse> uploadImages(
            Long hotelId,
            List<MultipartFile> files,
            List<String> altTexts);

    List<HotelImageResponse> getImagesByHotelId(Long hotelId);

    HotelImageResponse updateImage(Long imageId, UpdateHotelImageRequest request);

    HotelImageResponse setPrimaryImage(Long imageId);

    void deleteImage(Long imageId);
}
