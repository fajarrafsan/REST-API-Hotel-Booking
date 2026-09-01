package com.booking_service.client;

import com.booking_service.client.dto.*;
import com.booking_service.common.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@FeignClient(name = "room-service", path = "/api")
public interface RoomClient {

        @GetMapping("/rooms/{roomId}")
        ApiResponse<RoomSummaryResponse> getRoomById(@PathVariable("roomId") Long roomId);

        @GetMapping("/rooms/{roomId}/availability")
        ApiResponse<List<RoomAvailabilityResponse>> getAvailability(
                        @PathVariable("roomId") Long roomId,
                        @RequestParam("from") String from,
                        @RequestParam("to") String to);

        @GetMapping("/rooms/{roomId}/prices/quote")
        ApiResponse<RoomPriceQuoteResponse> quotePrice(
                        @PathVariable("roomId") Long roomId,
                        @RequestParam("date") String date);

        @PostMapping("/internal/rooms/{roomId}/availability/reserve")
        ApiResponse<Void> reserveAvailability(
                        @PathVariable("roomId") Long roomId,
                        @RequestBody ReserveAvailabilityRequest request);

        @PostMapping("/internal/rooms/{roomId}/availability/release")
        ApiResponse<Void> releaseAvailability(
                        @PathVariable("roomId") Long roomId,
                        @RequestBody ReleaseAvailabilityRequest request);

        @GetMapping("/internal/rooms/{roomId}/policies/refund")
        ApiResponse<RefundPolicyResponse> getRefundPolicy(@PathVariable("roomId") Long roomId);

        @GetMapping("/internal/rooms/units/{roomUnitId}")
        RoomUnitSummaryResponse getRoomUnit(@PathVariable("roomUnitId") Long roomUnitId);

        @PostMapping("/internal/rooms/units/{roomUnitId}/occupy")
        ApiResponse<Void> occupyRoomUnit(
                        @PathVariable("roomUnitId") Long roomUnitId,
                        @RequestParam("assignedToBookingId") Long assignedToBookingId);
        
        @PostMapping("/internal/rooms/units/{roomUnitId}/checkout")
        ApiResponse<Void> checkoutRoomUnit(
                        @PathVariable("roomUnitId") Long roomUnitId,
                        @RequestParam(value = "bookingId", required = false) Long bookingId);

        @PutMapping("/internal/rooms/units/{roomUnitId}/status")
        ApiResponse<Void> updateRoomUnitStatus(
                        @PathVariable("roomUnitId") Long roomUnitId,
                        @RequestParam("status") String status);
}
