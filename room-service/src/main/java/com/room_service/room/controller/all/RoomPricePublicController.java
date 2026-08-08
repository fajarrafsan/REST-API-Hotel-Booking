package com.room_service.room.controller.all;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.room_service.common.ApiResponse;
import com.room_service.common.ResponseFactory;
import com.room_service.room.dto.room_price.RoomPriceQuoteResponse;
import com.room_service.room.dto.room_price.RoomPriceResponse;
import com.room_service.room.service.room_price.RoomPriceService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
public class RoomPricePublicController {
    private final RoomPriceService roomPriceService;

    @GetMapping("/{roomId}/prices")
    public ResponseEntity<ApiResponse<List<RoomPriceResponse>>> getByRoomId(@PathVariable Long roomId) {
        log.info("[RoomPricePublicController] REST request to get price overrides for roomId: {}", roomId);

        List<RoomPriceResponse> response = roomPriceService.getByRoomId(roomId);

        log.info("[RoomPricePublicController] Successfully retrieved {} price overrides for roomId: {}",
                response.size(), roomId);

        return ResponseFactory.ok("Room prices retrieved successfully", response);
    }

    @GetMapping("/{roomId}/prices/quote")
    public ResponseEntity<ApiResponse<RoomPriceQuoteResponse>> quote(
            @PathVariable Long roomId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {

        log.info("[RoomPricePublicController] REST request to quote price for roomId: {} on date: {}", roomId, date);

        RoomPriceQuoteResponse response = roomPriceService.quote(roomId, date);

        log.info("[RoomPricePublicController] Price quote for roomId: {} on {}: {} (override: {})",
                roomId, date, response.getPricePerNight(), response.isFromOverride());

        return ResponseFactory.ok("Room price quoted successfully", response);
    }
}
