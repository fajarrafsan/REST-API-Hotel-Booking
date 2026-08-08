package com.room_service.room.dto.room_price;

import java.math.BigDecimal;
import java.time.LocalDate;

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
public class RoomPriceQuoteResponse {
    private Long roomId;
    private String roomName;
    private LocalDate date;
    private BigDecimal pricePerNight;
    private boolean fromOverride;
    private Long roomPriceId;
}
