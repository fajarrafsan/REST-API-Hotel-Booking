package com.room_service.room.service.room_price;

import java.time.LocalDate;
import java.util.List;

import com.room_service.room.dto.room_price.CreateRoomPriceRequest;
import com.room_service.room.dto.room_price.RoomPriceQuoteResponse;
import com.room_service.room.dto.room_price.RoomPriceResponse;
import com.room_service.room.dto.room_price.UpdateRoomPriceRequest;

public interface RoomPriceService {
    RoomPriceResponse create(Long roomId, CreateRoomPriceRequest request);
    List<RoomPriceResponse> getByRoomId(Long roomId);
    RoomPriceQuoteResponse quote(Long roomId, LocalDate date);
    RoomPriceResponse update(Long priceId, UpdateRoomPriceRequest request);
    void delete(Long priceId);
}
