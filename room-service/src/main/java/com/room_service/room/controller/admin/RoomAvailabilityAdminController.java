package com.room_service.room.controller.admin;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.room_service.common.ApiResponse;
import com.room_service.common.ResponseFactory;
import com.room_service.room.dto.availability.BulkUpsertRoomAvailabilityRequest;
import com.room_service.room.dto.availability.RoomAvailabilityResponse;
import com.room_service.room.dto.availability.RoomAvailabilityUpsertRequest;
import com.room_service.room.dto.availability.UpdateRoomAvailabilityRequest;
import com.room_service.room.service.room_availability.RoomAvailabilityService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/admin/rooms")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class RoomAvailabilityAdminController {

        private final RoomAvailabilityService roomAvailabilityService;

        @PostMapping("/{roomId}/availability")
        public ResponseEntity<ApiResponse<RoomAvailabilityResponse>> upsertAvailability(
                        @PathVariable Long roomId,
                        @Valid @RequestBody RoomAvailabilityUpsertRequest request) {

                log.info(
                                "[RoomAvailabilityAdminController] REST request to upsert availability for roomId: {}, request payload: {}",
                                roomId, request);

                RoomAvailabilityResponse response = roomAvailabilityService.upsertAvailability(roomId, request);

                log.info(
                                "[RoomAvailabilityAdminController] Successfully upserted availability for roomId: {}, availabilityId: {}",
                                roomId, response.getId());

                return ResponseFactory.created(
                                "Room availability saved successfully",
                                response);
        }

        @PostMapping("/{roomId}/availability/bulk")
        public ResponseEntity<ApiResponse<List<RoomAvailabilityResponse>>> bulkUpsertAvailability(
                        @PathVariable Long roomId,
                        @Valid @RequestBody BulkUpsertRoomAvailabilityRequest request) {

                log.info(
                                "[RoomAvailabilityAdminController] REST request to bulk upsert availability for roomId: {}, request payload: {}",
                                roomId, request);

                List<RoomAvailabilityResponse> response = roomAvailabilityService.bulkUpsertAvailability(roomId,
                                request);

                log.info("[RoomAvailabilityAdminController] Successfully bulk upserted {} availability records for roomId: {}",
                                response.size(), roomId);

                return ResponseFactory.created(
                                "Room availability saved successfully",
                                response);
        }

        @PatchMapping("/availability/{availabilityId}")
        public ResponseEntity<ApiResponse<RoomAvailabilityResponse>> updateAvailability(
                        @PathVariable Long availabilityId,
                        @Valid @RequestBody UpdateRoomAvailabilityRequest request) {

                log.info(
                                "[RoomAvailabilityAdminController] REST request to update availability with ID: {}, request payload: {}",
                                availabilityId, request);

                RoomAvailabilityResponse response = roomAvailabilityService.updateAvailability(availabilityId, request);

                log.info("[RoomAvailabilityAdminController] Successfully updated availability with ID: {}",
                                availabilityId);

                return ResponseFactory.ok(
                                "Room availability updated successfully",
                                response);
        }

        @DeleteMapping("/availability/{availabilityId}")
        public ResponseEntity<Void> deleteAvailability(@PathVariable Long availabilityId) {

                log.info("[RoomAvailabilityAdminController] REST request to delete availability with ID: {}",
                                availabilityId);

                roomAvailabilityService.deleteAvailability(availabilityId);

                log.info("[RoomAvailabilityAdminController] Successfully deleted availability with ID: {}",
                                availabilityId);

                return ResponseFactory.noContent();
        }

}