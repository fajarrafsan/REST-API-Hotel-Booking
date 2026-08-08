package com.room_service.room.controller.all;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.room_service.common.ApiResponse;
import com.room_service.common.ResponseFactory;
import com.room_service.room.dto.room.RoomResponse;
import com.room_service.room.service.room.RoomService;

import java.math.BigDecimal;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
public class RoomPublicController {
    private final RoomService roomService;

    @GetMapping
    public ResponseEntity<ApiResponse<PagedModel<RoomResponse>>> searchRooms(
            @RequestParam(required = false) Long hotelId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer minCapacity,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        log.info("[RoomPublicController] Room search. Hotel ID: {}, Keyword: '{}', Min Capacity: {}, Max Price: {}", 
                hotelId, keyword, minCapacity, maxPrice);

        Sort sort = direction.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        Pageable pageable = PageRequest.of(page, size, sort);

        Page<RoomResponse> response = roomService.searchRooms(hotelId, keyword, minCapacity, maxPrice, pageable);

        PagedModel<RoomResponse> pagedModel = new PagedModel<>(response);

        return ResponseFactory.ok("Rooms searched successfully", pagedModel);
    }

    @GetMapping("/{roomId}")
    public ResponseEntity<ApiResponse<RoomResponse>> getRoomById(@PathVariable Long roomId) {
        log.info("[RoomPublicController] REST request to get room details for roomId: {}", roomId);
        RoomResponse response = roomService.getRoomById(roomId);
        return ResponseFactory.ok("Room retrieved successfully", response);
    }
}