package com.hotel_service.hotel.mapper;

import org.springframework.stereotype.Component;

import com.hotel_service.hotel.dto.response.HotelImageResponse;
import com.hotel_service.hotel.models.HotelImage;

@Component
public class HotelImageMapper {

    public HotelImageResponse toResponse(HotelImage image) {
        return HotelImageResponse.builder()
                .id(image.getId())
                .hotelId(image.getHotel() != null ? image.getHotel().getId() : null)
                .imageUrl(image.getImageUrl())
                .publicId(image.getPublicId())
                .altText(image.getAltText())
                .displayOrder(image.getDisplayOrder())
                .isPrimary(image.getIsPrimary())
                .createdAt(image.getCreatedAt())
                .build();
    }
}
