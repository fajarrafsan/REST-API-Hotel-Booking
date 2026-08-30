package com.room_service.room.controller.admin;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.room_service.common.ApiResponse;
import com.room_service.common.ResponseFactory;
import com.room_service.room.dto.room_unit.BulkCreateRoomUnitRequest;
import com.room_service.room.dto.room_unit.CreateRoomUnitRequest;
import com.room_service.room.dto.room_unit.RoomInventorySummaryResponse;
import com.room_service.room.dto.room_unit.RoomUnitResponse;
import com.room_service.room.dto.room_unit.UpdateRoomUnitRequest;
import com.room_service.room.service.room_unit.RoomUnitService;
import com.room_service.room.service.room.RoomService;
import com.common.security.jwt.UserPrincipal;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/admin/rooms")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class RoomUnitController {

    private final RoomUnitService roomUnitService;
    private final RoomService roomService;

    /**
     * Real capacity numbers for the admin dashboard, counted from room_units.
     * Declared before the {@code /{roomId}/…} mappings so "inventory-summary"
     * is never parsed as a room ID.
     */
    @GetMapping("/inventory-summary")
    public ResponseEntity<ApiResponse<RoomInventorySummaryResponse>> getInventorySummary() {
        log.info("[RoomUnitController] REST request for system-wide room inventory summary");

        RoomInventorySummaryResponse response = roomUnitService.getInventorySummary();

        log.info("[RoomUnitController] Successfully built inventory summary. Total units: {}",
                response.getTotalUnits());
        return ResponseFactory.ok("Room inventory summary retrieved successfully", response);
    }

    @PostMapping("/{roomId}/units")
    public ResponseEntity<ApiResponse<RoomUnitResponse>> createUnit(
            @PathVariable Long roomId,
            @Valid @RequestBody CreateRoomUnitRequest request) {

        log.info("[RoomUnitController] REST request to create unit for roomId: {}, request payload: {}", roomId,
                request);

        RoomUnitResponse response = roomUnitService.createUnit(roomId, request);

        log.info("[RoomUnitController] Successfully created unit with ID: {} for roomId: {}", response.getId(), roomId);

        return ResponseFactory.created("Room unit created successfully", response);
    }

    @PostMapping("/{roomId}/units/bulk")
    public ResponseEntity<ApiResponse<List<RoomUnitResponse>>> bulkCreateUnits(
            @PathVariable Long roomId,
            @Valid @RequestBody BulkCreateRoomUnitRequest request) {

        log.info("[RoomUnitController] REST request to bulk create units for roomId: {}, request payload: {}", roomId,
                request);

        List<RoomUnitResponse> response = roomUnitService.bulkCreateUnits(roomId, request);

        log.info("[RoomUnitController] Successfully created {} units for roomId: {}", response.size(), roomId);

        return ResponseFactory.created("Room units created successfully", response);
    }

    @GetMapping("/{roomId}/units")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    public ResponseEntity<ApiResponse<List<RoomUnitResponse>>> getUnitsByRoomId(@PathVariable Long roomId) {

        log.info("[RoomUnitController] REST request to get units for roomId: {}", roomId);

        validateReceptionistHotelScope(roomId);

        List<RoomUnitResponse> response = roomUnitService.getUnitsByRoomId(roomId);

        log.info("[RoomUnitController] Successfully retrieved {} units for roomId: {}", response.size(), roomId);

        return ResponseFactory.ok("Room units retrieved successfully", response);
    }

    private void validateReceptionistHotelScope(Long roomId) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            throw new AccessDeniedException("Invalid authentication details");
        }
        if ("ADMIN".equalsIgnoreCase(principal.getRole())) {
            return;
        }
        if (!"RECEPTIONIST".equalsIgnoreCase(principal.getRole()) || principal.getHotelId() == null) {
            throw new AccessDeniedException("You are not authorized to access room inventory");
        }

        Long roomHotelId = roomService.getRoomById(roomId).getHotelId();
        if (!principal.getHotelId().equals(roomHotelId)) {
            log.warn("[RoomUnitController] Receptionist hotelId={} denied roomId={} hotelId={}",
                    principal.getHotelId(), roomId, roomHotelId);
            throw new AccessDeniedException("You are not authorized to access this hotel's room inventory");
        }
    }

    @PatchMapping("/units/{unitId}")
    public ResponseEntity<ApiResponse<RoomUnitResponse>> updateUnit(
            @PathVariable Long unitId,
            @Valid @RequestBody UpdateRoomUnitRequest request) {

        log.info("[RoomUnitController] REST request to update unit with ID: {}, request payload: {}", unitId, request);

        RoomUnitResponse response = roomUnitService.updateUnit(unitId, request);

        log.info("[RoomUnitController] Successfully updated unit with ID: {}", unitId);

        return ResponseFactory.ok("Room unit updated successfully", response);
    }

    @DeleteMapping("/units/{unitId}")
    public ResponseEntity<Void> deleteUnit(@PathVariable Long unitId) {

        log.info("[RoomUnitController] REST request to delete unit with ID: {}", unitId);

        roomUnitService.deleteUnit(unitId);

        log.info("[RoomUnitController] Successfully deleted unit with ID: {}", unitId);

        return ResponseFactory.noContent();
    }

    @PostMapping("/{roomUnitId}/occupy")
    public ResponseEntity<ApiResponse<Void>> occupyRoomUnit(
            @PathVariable Long roomUnitId,
            @RequestParam Long assignedToBookingId) {

        log.info("[RoomUnitController] Request OCCUPY masuk. RoomUnitId: {}, BookingId: {}",
                roomUnitId, assignedToBookingId);

        roomUnitService.markAsOccupied(roomUnitId);

        return ResponseFactory.ok("Room unit status updated to OCCUPIED", null);
    }

    @PostMapping("/{roomUnitId}/checkout")
    public ResponseEntity<ApiResponse<Void>> checkoutRoomUnit(
            @PathVariable Long roomUnitId,
            @RequestParam(required = false) Long bookingId) {
        log.info("[RoomUnitController] Request CHECKOUT entering for RoomUnitId: {}, BookingId: {}", roomUnitId, bookingId);

        roomUnitService.checkoutRoomUnit(roomUnitId, bookingId);

        return ResponseFactory.ok("Room unit status updated to DIRTY", null);
    }
}
