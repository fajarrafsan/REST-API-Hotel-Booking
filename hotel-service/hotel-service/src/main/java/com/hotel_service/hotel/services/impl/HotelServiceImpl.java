package com.hotel_service.hotel.services.impl;

import java.util.Objects;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.common.security.jwt.UserPrincipal;
import com.hotel_service.common.MessageConstants;
import com.hotel_service.exception.ResourceNotFoundException;
import com.hotel_service.hotel.dto.request.CreateHotelRequest;
import com.hotel_service.hotel.dto.request.UpdateHotelRequest;
import com.hotel_service.hotel.dto.response.HotelResponse;
import com.hotel_service.hotel.mapper.HotelMapper;
import com.hotel_service.hotel.models.Hotel;
import com.hotel_service.hotel.models.HotelStatus;
import com.hotel_service.hotel.models.PropertyType;
import com.hotel_service.hotel.repository.HotelRepository;
import com.hotel_service.hotel.repository.HotelSpecification;
import com.hotel_service.hotel.services.inter.HotelService;
import com.hotel_service.redis.HotelRedisService;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true) 
public class HotelServiceImpl implements HotelService {

        private final HotelRepository hotelRepository;
        private final HotelMapper hotelMapper;
        private final HotelRedisService hotelRedisService;

        @Override
        @Transactional 
        public HotelResponse createHotel(CreateHotelRequest request) {
                log.info("[HotelService] Attempting to create a new hotel with name: '{}'", request.getName());

                Hotel hotel = hotelMapper.toEntity(request);
                hotel.setStatus(HotelStatus.ACTIVE);

                UserPrincipal principal = getCurrentUser();
                log.info("[HotelService] Resolving current user for creation. User ID: {}", principal.getUserId());

                hotel.setCreatedBy(principal.getUserId());
                hotel.setUpdatedBy(principal.getUserId());

                Hotel savedHotel = hotelRepository.save(hotel);
                log.info("[HotelService] Successfully persisted hotel to database. ID: '{}', Name: '{}', Created By User ID: {}",
                                savedHotel.getId(), savedHotel.getName(), principal.getUserId());

                HotelResponse response = hotelMapper.toResponse(savedHotel);

                // Hapus cache search karena ada data baru
                hotelRedisService.deleteHotelSearchCache();
                log.info("[HotelService] Successfully evicted hotel search cache from Redis due to new entry.");

                return response;
        }

        @Override
        @Transactional 
        public HotelResponse updateHotel(Long id, UpdateHotelRequest request) {
                log.info("[HotelService] Request received to update hotel with ID: {}", id);

                Hotel hotel = getHotelEntityById(id);

                hotelMapper.updateEntity(hotel, request);
                UserPrincipal principal = getCurrentUser();
                log.info("[HotelService] Resolving current user for update. User ID: {}", principal.getUserId());

                hotel.setUpdatedBy(principal.getUserId());

                Hotel updatedHotel = hotelRepository.save(hotel);
                log.info("[HotelService] Hotel successfully updated in database. ID: '{}', Name: '{}', Updated By User ID: {}",
                                updatedHotel.getId(), updatedHotel.getName(), principal.getUserId());

                HotelResponse response = hotelMapper.toResponse(updatedHotel);

                hotelRedisService.deleteHotelById(id);
                hotelRedisService.deleteHotelSearchCache();
                log.info("[HotelService] Successfully evicted detail cache for hotel ID: {} and search cache from Redis.",
                                id);

                return response;
        }

        @Override
        public HotelResponse getHotelById(Long id) {
                log.info("[HotelService] Attempting to retrieve hotel by ID: {}", id);

                Optional<HotelResponse> cachedHotel = hotelRedisService.getHotelById(id);

                if (cachedHotel.isPresent()) {
                        HotelResponse cached = cachedHotel.get();
                        if (cached.getStatus() == HotelStatus.DELETED) {
                                hotelRedisService.deleteHotelById(id);
                                throw new ResourceNotFoundException("Hotel not found with id: " + id);
                        }
                        log.debug("[HotelService] Cache HIT for hotel ID: {}", id);
                        return cached;
                }

                log.info("[HotelService] Cache MISS for hotel ID: {}. Querying database...", id);

                Hotel hotel = getHotelEntityById(id);
                HotelResponse response = hotelMapper.toResponse(hotel);

                hotelRedisService.cacheHotelById(id, response);
                log.info("[HotelService] Successfully fetched from database and cached hotel ID: {}", id);

                return response;
        }

        @Override
        public HotelResponse getActiveHotelById(Long id) {
                HotelResponse hotel = getHotelById(id);
                if (hotel.getStatus() != HotelStatus.ACTIVE) {
                        log.warn("[HotelService] Public detail denied for hotel ID {} (status={})",
                                        id, hotel.getStatus());
                        throw new ResourceNotFoundException("Hotel not found with id: " + id);
                }
                return hotel;
        }

        @Override
        public Page<HotelResponse> getAllHotels(
                        String keyword,
                        String city,
                        HotelStatus status,
                        PropertyType propertyType,
                        @NonNull Pageable pageable) {

                String statusStr = status == null ? null : status.name();
                String propertyTypeStr = propertyType == null ? null : propertyType.name();
                int page = pageable.getPageNumber();
                int size = pageable.getPageSize();
                String sort = pageable.getSort().toString();

                log.info("[HotelService] Attempting to fetch paginated hotels with criteria -> keyword: '{}', city: '{}', status: '{}', propertyType: '{}', page: {}, size: {}, sort: '{}'",
                                keyword, city, statusStr, propertyTypeStr, page, size, sort);

                Optional<Page<HotelResponse>> cached = hotelRedisService.getHotelSearch(
                                keyword, city, statusStr, propertyTypeStr, page, size, sort);

                if (cached.isPresent()) {
                        log.info("[HotelService] Search cache HIT for criteria -> keyword: '{}', city: '{}', status: '{}', propertyType: '{}', page: {}",
                                        keyword, city, statusStr, propertyTypeStr, page);
                        return cached.get();
                }

                log.info("[HotelService] Search cache MISS for criteria -> keyword: '{}', city: '{}', status: '{}', propertyType: '{}', page: {}. Querying database...",
                                keyword, city, statusStr, propertyTypeStr, page);

                Specification<Hotel> spec = HotelSpecification.keywordContains(keyword)
                                .and(HotelSpecification.cityEquals(city))
                                .and(HotelSpecification.statusEquals(status))
                                .and(HotelSpecification.propertyTypeEquals(propertyType));

                Page<HotelResponse> result = hotelRepository.findAll(spec, pageable)
                                .map(hotelMapper::toResponse);

                hotelRedisService.cacheHotelSearch(
                                keyword, city, statusStr, propertyTypeStr, page, size, sort, result);
                log.info("[HotelService] Successfully fetched search results from database (Total elements: {}) and saved to cache.",
                                result.getTotalElements());

                return result;
        }

        @Override
        @Transactional 
        public void deleteHotel(Long id) {
                log.info("[HotelService] Request received to soft-delete hotel with ID: {}", id);

                UserPrincipal principal = getCurrentUser();
                Hotel hotel = getHotelEntityById(id);

                hotel.setStatus(HotelStatus.DELETED);
                hotel.setUpdatedBy(principal.getUserId());
                hotelRepository.save(hotel);

                log.info("[HotelService] Hotel successfully soft-deleted in database. ID: '{}', Name: '{}', Deleted By User ID: {}",
                                hotel.getId(), hotel.getName(), principal.getUserId());

                hotelRedisService.deleteHotelById(id);
                hotelRedisService.deleteHotelSearchCache();
                log.info("[HotelService] Successfully evicted cache for deleted hotel ID: {} and search cache from Redis.",
                                id);
        }

        // ==========================================
        // PRIVATE HELPER METHODS
        // ==========================================

        private UserPrincipal getCurrentUser() {
                Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

                // Menggunakan pattern matching instanceof Java 14+ agar lebih aman & clean
                if (authentication == null || !authentication.isAuthenticated()
                                || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
                        log.warn("[HotelService] Security Alert: Access denied. Anonymous or unauthenticated request attempted.");
                        throw new AccessDeniedException("User not authenticated");
                }

                return principal;
        }

        private Hotel getHotelEntityById(Long id) {
                Objects.requireNonNull(id, "id must not be null");
                return hotelRepository.findById(id)
                                .filter(hotel -> hotel.getStatus() != HotelStatus.DELETED)
                                .orElseThrow(() -> {
                                        log.warn("[HotelService] Resource lookup failed. Hotel with ID {} is either non-existent or soft-deleted.",
                                                        id);
                                        return new ResourceNotFoundException(MessageConstants.HOTEL_NOT_FOUND);
                                });
        }
}