package com.hotel_service.hotel.services.impl;

import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.common.security.jwt.UserPrincipal;
import com.hotel_service.exception.ResourceNotFoundException;
import com.hotel_service.hotel.dto.response.WishlistItemResponse;
import com.hotel_service.hotel.dto.response.WishlistStatusResponse;
import com.hotel_service.hotel.mapper.HotelMapper;
import com.hotel_service.hotel.models.Hotel;
import com.hotel_service.hotel.models.HotelStatus;
import com.hotel_service.hotel.models.HotelWishlist;
import com.hotel_service.hotel.repository.HotelRepository;
import com.hotel_service.hotel.repository.HotelWishlistRepository;
import com.hotel_service.hotel.services.inter.HotelService;
import com.hotel_service.hotel.services.inter.WishlistService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class WishlistServiceImpl implements WishlistService {

    private final HotelWishlistRepository wishlistRepository;
    private final HotelRepository hotelRepository;
    private final HotelService hotelService;
    private final HotelMapper hotelMapper;

    @Override
    @Transactional(readOnly = true)
    public List<WishlistItemResponse> listMine() {
        Long userId = currentUserId();
        return wishlistRepository.findByUserIdWithHotel(userId, HotelStatus.DELETED).stream()
                .filter(w -> w.getHotel().getStatus() == HotelStatus.ACTIVE)
                .map(this::toItem)
                .toList();
    }

    @Override
    @Transactional
    public WishlistItemResponse add(Long hotelId) {
        Long userId = currentUserId();
        hotelService.getActiveHotelById(hotelId);

        return wishlistRepository.findByUserIdAndHotel_Id(userId, hotelId)
                .map(existing -> {
                    log.info("[Wishlist] User {} already wishlisted hotel {}", userId, hotelId);
                    return toItem(existing);
                })
                .orElseGet(() -> {
                    Hotel hotel = hotelRepository.findById(hotelId)
                            .orElseThrow(() -> new ResourceNotFoundException("Hotel not found with id: " + hotelId));
                    HotelWishlist saved = wishlistRepository.save(HotelWishlist.builder()
                            .userId(userId)
                            .hotel(hotel)
                            .build());
                    log.info("[Wishlist] User {} added hotel {} to wishlist (id={})",
                            userId, hotelId, saved.getId());
                    return toItem(saved);
                });
    }

    @Override
    @Transactional
    public void remove(Long hotelId) {
        Long userId = currentUserId();
        HotelWishlist existing = wishlistRepository.findByUserIdAndHotel_Id(userId, hotelId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Wishlist entry not found for hotel id: " + hotelId));
        wishlistRepository.delete(existing);
        log.info("[Wishlist] User {} removed hotel {} from wishlist", userId, hotelId);
    }

    @Override
    @Transactional(readOnly = true)
    public WishlistStatusResponse status(Long hotelId) {
        Long userId = currentUserId();
        boolean wishlisted = wishlistRepository.existsByUserIdAndHotel_Id(userId, hotelId);
        return WishlistStatusResponse.builder()
                .hotelId(hotelId)
                .wishlisted(wishlisted)
                .build();
    }

    private WishlistItemResponse toItem(HotelWishlist wishlist) {
        return WishlistItemResponse.builder()
                .id(wishlist.getId())
                .hotelId(wishlist.getHotel().getId())
                .createdAt(wishlist.getCreatedAt())
                .hotel(hotelMapper.toResponse(wishlist.getHotel()))
                .build();
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            throw new AccessDeniedException("User not authenticated");
        }
        return principal.getUserId();
    }
}
