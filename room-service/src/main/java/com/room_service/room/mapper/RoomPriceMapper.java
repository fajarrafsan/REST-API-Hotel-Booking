package com.room_service.room.mapper;

import java.time.LocalDate;

import org.springframework.stereotype.Component;

import com.room_service.room.dto.room_price.CreateRoomPriceRequest;
import com.room_service.room.dto.room_price.RoomPriceQuoteResponse;
import com.room_service.room.dto.room_price.RoomPriceResponse;
import com.room_service.room.dto.room_price.UpdateRoomPriceRequest;
import com.room_service.room.model.room.Room;
import com.room_service.room.model.room_price.RoomPrice;
import com.room_service.room.model.room_price.RoomPriceStatus;

@Component
public class RoomPriceMapper {
    public RoomPrice toEntity(Room room, CreateRoomPriceRequest request) {
        return RoomPrice.builder()
                .room(room)
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .pricePerNight(request.getPricePerNight())
                .status(RoomPriceStatus.ACTIVE)
                .notes(request.getNotes())
                .build();
    }

    public void updateEntityFromRequest(UpdateRoomPriceRequest request, RoomPrice price) {
        if (request.getStartDate() != null) price.setStartDate(request.getStartDate());
        if (request.getEndDate() != null) price.setEndDate(request.getEndDate());
        if (request.getPricePerNight() != null) price.setPricePerNight(request.getPricePerNight());
        if (request.getStatus() != null) price.setStatus(request.getStatus());
        if (request.getNotes() != null) price.setNotes(request.getNotes());
    }

    public RoomPriceResponse toResponse(RoomPrice price) {
        return RoomPriceResponse.builder()
                .id(price.getId())
                .roomId(price.getRoom().getId())
                .roomName(price.getRoom().getRoomName())
                .startDate(price.getStartDate())
                .endDate(price.getEndDate())
                .pricePerNight(price.getPricePerNight())
                .status(price.getStatus())
                .notes(price.getNotes())
                .createdAt(price.getCreatedAt())
                .updatedAt(price.getUpdatedAt())
                .build();
    }

    public RoomPriceQuoteResponse toQuoteResponse(Room room, LocalDate date, RoomPrice price) {
        return RoomPriceQuoteResponse.builder()
                .roomId(room.getId())
                .roomName(room.getRoomName())
                .date(date)
                .pricePerNight(price != null ? price.getPricePerNight() : room.getBasePrice())
                .fromOverride(price != null)
                .roomPriceId(price != null ? price.getId() : null)
                .build();
    }
}
