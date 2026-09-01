package com.hotel_service.hotel.controllers;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.hotel_service.common.ApiResponse;
import com.hotel_service.common.MessageConstants;
import com.hotel_service.common.ResponseFactory;
import com.hotel_service.hotel.dto.response.WishlistItemResponse;
import com.hotel_service.hotel.dto.response.WishlistStatusResponse;
import com.hotel_service.hotel.services.inter.WishlistService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/wishlists")
@RequiredArgsConstructor
public class WishlistController {

    private final WishlistService wishlistService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<WishlistItemResponse>>> listMine() {
        log.info("[WishlistController] List wishlist for current user");
        return ResponseFactory.ok(MessageConstants.WISHLIST_RETRIEVED, wishlistService.listMine());
    }

    @PostMapping("/{hotelId}")
    public ResponseEntity<ApiResponse<WishlistItemResponse>> add(@PathVariable Long hotelId) {
        log.info("[WishlistController] Add hotel {} to wishlist", hotelId);
        return ResponseFactory.ok(MessageConstants.WISHLIST_ADDED, wishlistService.add(hotelId));
    }

    @DeleteMapping("/{hotelId}")
    public ResponseEntity<ApiResponse<Void>> remove(@PathVariable Long hotelId) {
        log.info("[WishlistController] Remove hotel {} from wishlist", hotelId);
        wishlistService.remove(hotelId);
        return ResponseFactory.ok(MessageConstants.WISHLIST_REMOVED, null);
    }

    @GetMapping("/{hotelId}/status")
    public ResponseEntity<ApiResponse<WishlistStatusResponse>> status(@PathVariable Long hotelId) {
        log.info("[WishlistController] Wishlist status for hotel {}", hotelId);
        return ResponseFactory.ok(MessageConstants.WISHLIST_STATUS, wishlistService.status(hotelId));
    }
}
