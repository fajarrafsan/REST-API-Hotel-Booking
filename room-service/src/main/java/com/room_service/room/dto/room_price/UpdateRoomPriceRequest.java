package com.room_service.room.dto.room_price;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.room_service.room.model.room_price.RoomPriceStatus;

import jakarta.validation.constraints.DecimalMin;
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
public class UpdateRoomPriceRequest {

    private LocalDate startDate;

    private LocalDate endDate;

    @DecimalMin(value = "0.0", inclusive = false, message = "Price must be greater than 0")
    private BigDecimal pricePerNight;

    private RoomPriceStatus status;

    @Size(max = 500, message = "Notes cannot exceed 500 characters")
    private String notes;
}
