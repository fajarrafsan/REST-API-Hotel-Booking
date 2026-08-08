package com.room_service.room.controller.all;

import com.room_service.common.ApiResponse;
import com.room_service.common.ResponseFactory;
import com.room_service.room.dto.availability.RoomAvailabilityResponse;
import com.room_service.room.service.room_availability.RoomAvailabilityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
public class RoomAvailabilityPublicController {

        private final RoomAvailabilityService roomAvailabilityService;

        @GetMapping("/{roomId}/availability")
        public ResponseEntity<ApiResponse<List<RoomAvailabilityResponse>>> getAvailability(
                        @PathVariable Long roomId,
                        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {

                log.info("[RoomAvailabilityPublicController] REST request to get availability for roomId: {}, from: {}, to: {}",
                                roomId, from, to);

                List<RoomAvailabilityResponse> response = roomAvailabilityService.getByRoomIdAndDateRange(roomId, from,
                                to);

                log.info("[RoomAvailabilityPublicController] Successfully retrieved {} availability records for roomId: {}",
                                response.size(), roomId);

                return ResponseFactory.ok(
                                "Room availability retrieved successfully",
                                response);
        }
}
