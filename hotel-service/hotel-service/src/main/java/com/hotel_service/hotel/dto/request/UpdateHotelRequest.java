package com.hotel_service.hotel.dto.request;

import java.time.LocalTime;

import com.hotel_service.hotel.models.HotelStatus;
import com.hotel_service.hotel.models.PropertyType;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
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
public class UpdateHotelRequest {

    @NotBlank(message = "Hotel name is required")
    @Size(max = 150, message = "Hotel name must not exceed 150 characters")
    private String name;

    @NotBlank(message = "Description is required")
    private String description;

    @NotNull(message = "Star rating is required")
    @Min(value = 1, message = "Star rating must be at least 1")
    @Max(value = 5, message = "Star rating must be at most 5")
    private Integer starRating;

    @NotBlank(message = "Phone is required")
    private String phone;

    @Email(message = "Invalid email format")
    private String email;

    @Size(max = 255)
    private String website;

    @NotBlank(message = "Country is required")
    private String country;

    @NotBlank(message = "Province is required")
    private String province;

    @NotBlank(message = "City is required")
    private String city;

    private String district;

    private String postalCode;

    @NotBlank(message = "Address is required")
    private String address;

    private Double latitude;

    private Double longitude;

    @NotNull(message = "Check in time is required")
    private LocalTime checkInTime;

    @NotNull(message = "Check out time is required")
    private LocalTime checkOutTime;

    @Size(max = 255)
    private String thumbnailUrl;

    private PropertyType propertyType;

    @NotNull(message = "Hotel status is required")
    private HotelStatus status;

}
