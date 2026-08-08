package com.hotel_service.hotel.dto.request;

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
public class UpdateHotelImageRequest {

    private String altText;
    private Integer displayOrder;
    private Boolean isPrimary;
}