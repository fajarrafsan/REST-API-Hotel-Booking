package com.hotel_service.hotel.mapper;

import org.springframework.stereotype.Component;

import com.hotel_service.hotel.dto.request.CreateHotelRequest;
import com.hotel_service.hotel.dto.request.UpdateHotelRequest;
import com.hotel_service.hotel.dto.response.HotelResponse;
import com.hotel_service.hotel.models.Hotel;
import com.hotel_service.hotel.models.PropertyType;

@Component
public class HotelMapper {

    public Hotel toEntity(CreateHotelRequest request) {

        return Hotel.builder()
                .name(request.getName())
                .description(request.getDescription())
                .starRating(request.getStarRating())
                .phone(request.getPhone())
                .email(request.getEmail())
                .website(request.getWebsite())
                .country(request.getCountry())
                .province(request.getProvince())
                .city(request.getCity())
                .district(request.getDistrict())
                .postalCode(request.getPostalCode())
                .address(request.getAddress())
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .checkInTime(request.getCheckInTime())
                .checkOutTime(request.getCheckOutTime())
                .thumbnailUrl(request.getThumbnailUrl())
                .propertyType(request.getPropertyType() != null ? request.getPropertyType() : PropertyType.HOTEL)
                .build();

    }

    public void updateEntity(Hotel hotel, UpdateHotelRequest request) {

        hotel.setName(request.getName());
        hotel.setDescription(request.getDescription());
        hotel.setStarRating(request.getStarRating());
        hotel.setPhone(request.getPhone());
        hotel.setEmail(request.getEmail());
        hotel.setWebsite(request.getWebsite());
        hotel.setCountry(request.getCountry());
        hotel.setProvince(request.getProvince());
        hotel.setCity(request.getCity());
        hotel.setDistrict(request.getDistrict());
        hotel.setPostalCode(request.getPostalCode());
        hotel.setAddress(request.getAddress());
        hotel.setLatitude(request.getLatitude());
        hotel.setLongitude(request.getLongitude());
        hotel.setCheckInTime(request.getCheckInTime());
        hotel.setCheckOutTime(request.getCheckOutTime());
        hotel.setThumbnailUrl(request.getThumbnailUrl());
        if (request.getPropertyType() != null) {
            hotel.setPropertyType(request.getPropertyType());
        }
        hotel.setStatus(request.getStatus());

    }

    public HotelResponse toResponse(Hotel hotel) {

        return HotelResponse.builder()
        
                .id(hotel.getId())
                .name(hotel.getName())
                .description(hotel.getDescription())
                .starRating(hotel.getStarRating())
                .phone(hotel.getPhone())
                .email(hotel.getEmail())
                .website(hotel.getWebsite())
                .country(hotel.getCountry())
                .province(hotel.getProvince())
                .city(hotel.getCity())
                .district(hotel.getDistrict())
                .postalCode(hotel.getPostalCode())
                .address(hotel.getAddress())
                .latitude(hotel.getLatitude())
                .longitude(hotel.getLongitude())
                .checkInTime(hotel.getCheckInTime())
                .checkOutTime(hotel.getCheckOutTime())
                .thumbnailUrl(hotel.getThumbnailUrl())
                .propertyType(hotel.getPropertyType() != null ? hotel.getPropertyType() : PropertyType.HOTEL)
                .status(hotel.getStatus())
                .createdAt(hotel.getCreatedAt())
                .updatedAt(hotel.getUpdatedAt())
                .createdBy(hotel.getCreatedBy())
                .updatedBy(hotel.getUpdatedBy())
                .build();

    }
}
