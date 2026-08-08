package com.room_service.room.dto.room_price;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.room_service.room.model.room_price.RoomPriceStatus;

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
public class RoomPriceResponse {

    private Long id;
    private Long roomId;
    private String roomName;

    private LocalDate startDate;
    private LocalDate endDate;
    private BigDecimal pricePerNight;

    private RoomPriceStatus status;
    private String notes;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
