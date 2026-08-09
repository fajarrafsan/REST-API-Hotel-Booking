package com.hotel_service.hotel.dto.response;

import java.time.LocalDateTime;
import java.time.LocalTime;

import com.hotel_service.hotel.models.HotelStatus;
import com.hotel_service.hotel.models.PropertyType;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HotelResponse {
    
    private Long id;
    private String name;
    private String description;
    private Integer starRating;
    private String phone;
    private String email;
    private String website;
    private String country;
    private String province;
    private String city;
    private String district;
    private String postalCode;
    private String address;
    private Double latitude;
    private Double longitude;
    private LocalTime checkInTime;
    private LocalTime checkOutTime;
    private String thumbnailUrl;
    private PropertyType propertyType;
    private HotelStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Long createdBy;
    private Long updatedBy;
    
}
