package com.hotel_service.redis;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hotel_service.hotel.dto.CachedPage;
import com.hotel_service.hotel.dto.response.FacilityResponse;
import com.hotel_service.hotel.dto.response.HotelImageResponse;
import com.hotel_service.hotel.dto.response.HotelResponse;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class HotelRedisService {

    private final RedisService redisService;
    private final ObjectMapper objectMapper;

    private static final Duration HOTEL_CACHE_TTL = Duration.ofMinutes(10);
    private static final Duration SEARCH_CACHE_TTL = Duration.ofMinutes(5);
    private static final Duration IMAGES_CACHE_TTL = Duration.ofMinutes(10);
    private static final Duration FACILITIES_CACHE_TTL = Duration.ofMinutes(10);

    // ==========================================
    // CACHE: HOTEL BY ID
    // ==========================================

    public void cacheHotelById(Long hotelId, HotelResponse response) {
        String key = RedisKeyPrefix.hotelByIdKey(hotelId);
        writeToCache(key, response, HOTEL_CACHE_TTL);
        log.debug("[Redis] Successfully cached hotel ID: {} with key: '{}'", hotelId, key);
    }

    public Optional<HotelResponse> getHotelById(Long hotelId) {
        String key = RedisKeyPrefix.hotelByIdKey(hotelId);
        Optional<HotelResponse> response = getFromCache(key, HotelResponse.class);
        response.ifPresent(r -> log.debug("[Redis] Cache hit for hotel ID: {}", hotelId));
        return response;
    }

    public void deleteHotelById(Long hotelId) {
        redisService.delete(RedisKeyPrefix.hotelByIdKey(hotelId));
        log.debug("[Redis] Cache invalidated (deleted) for hotel ID: {}", hotelId);
    }

    // ==========================================
    // CACHE: HOTEL SEARCH (PAGINATION)
    // ==========================================

    public void cacheHotelSearch(
            String keyword, String city, String status, String propertyType,
            int page, int size, String sort,
            Page<HotelResponse> result) {

        String key = RedisKeyPrefix.hotelSearchKey(keyword, city, status, propertyType, page, size, sort);

        CachedPage<HotelResponse> cachedPage = CachedPage.<HotelResponse>builder()
                .content(result.getContent())
                .totalElements(result.getTotalElements())
                .number(result.getNumber())
                .size(result.getSize())
                .build();

        writeToCache(key, cachedPage, SEARCH_CACHE_TTL);
        log.debug("[Redis] Cached search results for key: '{}'. Found {} items.", key, result.getContent().size());
    }

    public Optional<Page<HotelResponse>> getHotelSearch(
            String keyword, String city, String status, String propertyType,
            int page, int size, String sort) {

        String key = RedisKeyPrefix.hotelSearchKey(keyword, city, status, propertyType, page, size, sort);

        return getFromCache(key, new TypeReference<CachedPage<HotelResponse>>() {})
                .map(cachedPage -> {
                    log.debug("[Redis] Cache hit for search key: {}", key);
                    List<HotelResponse> content = Objects.requireNonNullElse(cachedPage.getContent(), Collections.emptyList());
                    return new PageImpl<>(
                            content,
                            PageRequest.of(cachedPage.getNumber(), cachedPage.getSize()),
                            cachedPage.getTotalElements()
                    );
                });
    }

    public void deleteHotelSearchCache() {
        Set<String> keys = redisService.scanKeys(RedisKeyPrefix.HOTEL_SEARCH + "*");

        if (!keys.isEmpty()) {
            keys.forEach(redisService::delete);
            log.debug("[Redis] Successfully cleared {} search cache keys.", keys.size());
        } else {
            log.debug("[Redis] No search cache keys found to clear.");
        }
    }

    // ==========================================
    // CACHE: HOTEL IMAGES (LIST)
    // ==========================================

    public void cacheHotelImages(Long hotelId, List<HotelImageResponse> images) {
        String key = RedisKeyPrefix.hotelImagesKey(hotelId);
        writeToCache(key, images, IMAGES_CACHE_TTL);
        log.debug("[Redis] Cached {} images for hotel ID: {}", images.size(), hotelId);
    }

    public Optional<List<HotelImageResponse>> getHotelImages(Long hotelId) {
        String key = RedisKeyPrefix.hotelImagesKey(hotelId);
        Optional<List<HotelImageResponse>> images = getFromCache(key, new TypeReference<>() {});
        images.ifPresent(img -> log.debug("[Redis] Cache hit for hotel images, hotel ID: {}", hotelId));
        return images;
    }

    public void deleteHotelImages(Long hotelId) {
        redisService.delete(RedisKeyPrefix.hotelImagesKey(hotelId));
        log.debug("[Redis] Cache invalidated for hotel images, hotel ID: {}", hotelId);
    }

    // ==========================================
    // CACHE: HOTEL FACILITIES (LIST)
    // ==========================================

    public void cacheHotelFacilities(Long hotelId, List<FacilityResponse> facilities) {
        String key = RedisKeyPrefix.hotelFacilitiesKey(hotelId);
        writeToCache(key, facilities, FACILITIES_CACHE_TTL);
        log.debug("[Redis] Cached {} facilities for hotel ID: {}", facilities.size(), hotelId);
    }

    public Optional<List<FacilityResponse>> getHotelFacilities(Long hotelId) {
        String key = RedisKeyPrefix.hotelFacilitiesKey(hotelId);
        Optional<List<FacilityResponse>> facilities = getFromCache(key, new TypeReference<>() {});
        facilities.ifPresent(fac -> log.debug("[Redis] Cache hit for hotel facilities, hotel ID: {}", hotelId));
        return facilities;
    }

    public void deleteHotelFacilities(Long hotelId) {
        redisService.delete(RedisKeyPrefix.hotelFacilitiesKey(hotelId));
        log.debug("[Redis] Cache invalidated for hotel facilities, hotel ID: {}", hotelId);
    }

    // ==========================================
    // HELPER PENANGANAN SERIALISASI (Clean Code)
    // ==========================================

    /**
     * Memproses serialisasi objek Java ke JSON string secara terpusat untuk penulisan cache.
     */
    private void writeToCache(String key, Object value, Duration ttl) {
        try {
            String json = objectMapper.writeValueAsString(value);
            redisService.set(key, json, ttl);
        } catch (JsonProcessingException ex) {
            log.error("[Redis] Failed to serialize object for key '{}': {}", key, ex.getMessage(), ex);
        }
    }

    /**
     * Mengambil dan mendeserialisasi data untuk objek/kelas tunggal (non-generik).
     */
    private <T> Optional<T> getFromCache(String key, Class<T> clazz) {
        return redisService.get(key)
                .flatMap(value -> {
                    try {
                        return Optional.ofNullable(objectMapper.readValue(value, clazz));
                    } catch (JsonProcessingException ex) {
                        log.warn("[Redis] Failed to deserialize cache for key '{}'. Corrupt cache deleted. Error: {}", key, ex.getMessage());
                        redisService.delete(key);
                        return Optional.empty();
                    }
                });
    }

    /**
     * Mengambil dan mendeserialisasi data dengan TypeReference (untuk objek generik seperti List<T> atau CachedPage<T>).
     */
    private <T> Optional<T> getFromCache(String key, TypeReference<T> typeReference) {
        return redisService.get(key)
                .flatMap(value -> {
                    try {
                        return Optional.ofNullable(objectMapper.readValue(value, typeReference));
                    } catch (JsonProcessingException ex) {
                        log.warn("[Redis] Failed to deserialize complex cache for key '{}'. Corrupt cache deleted. Error: {}", key, ex.getMessage());
                        redisService.delete(key);
                        return Optional.empty();
                    }
                });
    }
}