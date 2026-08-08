package com.room_service.room.controller.all;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.room_service.common.ApiResponse;
import com.room_service.common.ResponseFactory;
import com.room_service.room.dto.amenity.RoomAmenityGroupResponse;
import com.room_service.room.dto.amenity.RoomAmenityResponse;
import com.room_service.room.service.room_amenity.RoomAmenityService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
public class RoomAmenityPublicController {
        private final RoomAmenityService roomAmenityService;

        @GetMapping("/{roomId}/amenities")
        public ResponseEntity<ApiResponse<List<RoomAmenityResponse>>> getAmenitiesByRoomId(
                        @PathVariable Long roomId) {

                log.info("[RoomAmenityPublicController] REST request to get amenities for roomId: {}", roomId);

                List<RoomAmenityResponse> response = roomAmenityService.getByRoomId(roomId);

                log.info("[RoomAmenityPublicController] Successfully retrieved {} amenities for roomId: {}",
                                response.size(), roomId);

                return ResponseFactory.ok(
                                "Room amenities retrieved successfully",
                                response);
        }

        @GetMapping("/{roomId}/amenities/top")
        public ResponseEntity<ApiResponse<List<RoomAmenityResponse>>> getTopAmenitiesByRoomId(
                        @PathVariable Long roomId) {

                log.info("[RoomAmenityPublicController] REST request to get top amenities for roomId: {}", roomId);

                List<RoomAmenityResponse> response = roomAmenityService.getTopByRoomId(roomId);

                log.info("[RoomAmenityPublicController] Successfully retrieved {} top amenities for roomId: {}",
                                response.size(), roomId);

                return ResponseFactory.ok(
                                "Room top amenities retrieved successfully",
                                response);
        }

        @GetMapping("/{roomId}/amenities/grouped")
        public ResponseEntity<ApiResponse<List<RoomAmenityGroupResponse>>> getGroupedAmenitiesByRoomId(
                        @PathVariable Long roomId) {

                log.info("[RoomAmenityPublicController] REST request to get grouped amenities for roomId: {}", roomId);

                List<RoomAmenityGroupResponse> response = roomAmenityService.getGroupedByRoomId(roomId);

                log.info("[RoomAmenityPublicController] Successfully retrieved {} amenity groups for roomId: {}",
                                response.size(), roomId);

                return ResponseFactory.ok(
                                "Room amenities grouped retrieved successfully",
                                response);
        }
}
