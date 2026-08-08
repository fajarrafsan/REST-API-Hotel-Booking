package com.room_service.redis;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.room_service.room.dto.amenity.AmenityGroupResponse;
import com.room_service.room.dto.amenity.AmenityResponse;
import com.room_service.room.dto.amenity.RoomAmenityGroupResponse;
import com.room_service.room.dto.amenity.RoomAmenityResponse;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class AmenityRedisService {
    private final RedisService redisService;
    private final ObjectMapper objectMapper;

    private static final Duration AMENITIES_ALL_TTL = Duration.ofMinutes(30);
    private static final Duration AMENITY_BY_ID_TTL = Duration.ofMinutes(10);
    private static final Duration ROOM_AMENITIES_TTL = Duration.ofMinutes(10);
    private static final Duration AMENITIES_TOP_TTL = Duration.ofMinutes(30);
    private static final Duration AMENITIES_GROUPED_TTL = Duration.ofMinutes(30);

    // ==========================================
    // CACHE: ALL AMENITIES
    // ==========================================

    public void cacheAllAmenities(List<AmenityResponse> amenities) {
        String key = RedisKeyPrefix.amenitiesAllKey();
        writeToCache(key, amenities, AMENITIES_ALL_TTL);
        log.debug("[Redis] Cached {} amenities (all)", amenities.size());
    }

    public Optional<List<AmenityResponse>> getAllAmenities() {
        String key = RedisKeyPrefix.amenitiesAllKey();
        return getFromCache(key, new TypeReference<>() {
        });
    }

    public void deleteAllAmenities() {
        redisService.delete(RedisKeyPrefix.amenitiesAllKey());
        log.debug("[Redis] Cache invalidated for all amenities");
    }

    // ==========================================
    // CACHE: AMENITY BY ID
    // ==========================================

    public void cacheAmenityById(Long amenityId, AmenityResponse response) {
        String key = RedisKeyPrefix.amenityByIdKey(amenityId);
        writeToCache(key, response, AMENITY_BY_ID_TTL);
        log.debug("[Redis] Cached amenity ID: {}", amenityId);
    }

    public Optional<AmenityResponse> getAmenityById(Long amenityId) {
        String key = RedisKeyPrefix.amenityByIdKey(amenityId);
        return getFromCache(key, AmenityResponse.class);
    }

    public void deleteAmenityById(Long amenityId) {
        redisService.delete(RedisKeyPrefix.amenityByIdKey(amenityId));
        log.debug("[Redis] Cache invalidated for amenity ID: {}", amenityId);
    }

    // ==========================================
    // CACHE: TOP AMENITIES
    // ==========================================

    public void cacheTopAmenities(List<AmenityResponse> amenities) {
        String key = RedisKeyPrefix.amenitiesTopKey();
        writeToCache(key, amenities, AMENITIES_TOP_TTL);
        log.debug("[Redis] Cached {} top amenities", amenities.size());
    }

    public Optional<List<AmenityResponse>> getTopAmenities() {
        String key = RedisKeyPrefix.amenitiesTopKey();
        return getFromCache(key, new TypeReference<>() {
        });
    }

    public void deleteTopAmenities() {
        redisService.delete(RedisKeyPrefix.amenitiesTopKey());
        log.debug("[Redis] Cache invalidated for top amenities");
    }

    // ==========================================
    // CACHE: GROUPED AMENITIES
    // ==========================================

    public void cacheGroupedAmenities(List<AmenityGroupResponse> grouped) {
        String key = RedisKeyPrefix.amenitiesGroupedKey();
        writeToCache(key, grouped, AMENITIES_GROUPED_TTL);
        log.debug("[Redis] Cached {} amenity groups", grouped.size());
    }

    public Optional<List<AmenityGroupResponse>> getGroupedAmenities() {
        String key = RedisKeyPrefix.amenitiesGroupedKey();
        return getFromCache(key, new TypeReference<>() {
        });
    }

    public void deleteGroupedAmenities() {
        redisService.delete(RedisKeyPrefix.amenitiesGroupedKey());
        log.debug("[Redis] Cache invalidated for grouped amenities");
    }

    // ==========================================
    // CACHE: ROOM AMENITIES (LIST)
    // ==========================================

    public void cacheRoomAmenities(Long roomId, List<RoomAmenityResponse> amenities) {
        String key = RedisKeyPrefix.roomAmenitiesKey(roomId);
        writeToCache(key, amenities, ROOM_AMENITIES_TTL);
        log.debug("[Redis] Cached {} amenities for room ID: {}", amenities.size(), roomId);
    }

    public Optional<List<RoomAmenityResponse>> getRoomAmenities(Long roomId) {
        String key = RedisKeyPrefix.roomAmenitiesKey(roomId);
        return getFromCache(key, new TypeReference<>() {
        });
    }

    public void deleteRoomAmenities(Long roomId) {
        redisService.delete(RedisKeyPrefix.roomAmenitiesKey(roomId));
        log.debug("[Redis] Cache invalidated for room amenities, room ID: {}", roomId);
    }

    // ==========================================
    // CACHE: ROOM AMENITIES (TOP)
    // ==========================================

    public void cacheRoomAmenitiesTop(Long roomId, List<RoomAmenityResponse> amenities) {
        String key = RedisKeyPrefix.roomAmenitiesTopKey(roomId);
        writeToCache(key, amenities, ROOM_AMENITIES_TTL);
        log.debug("[Redis] Cached {} top amenities for room ID: {}", amenities.size(), roomId);
    }

    public Optional<List<RoomAmenityResponse>> getRoomAmenitiesTop(Long roomId) {
        String key = RedisKeyPrefix.roomAmenitiesTopKey(roomId);
        return getFromCache(key, new TypeReference<>() {
        });
    }

    public void deleteRoomAmenitiesTop(Long roomId) {
        redisService.delete(RedisKeyPrefix.roomAmenitiesTopKey(roomId));
        log.debug("[Redis] Cache invalidated for top room amenities, room ID: {}", roomId);
    }

    // ==========================================
    // CACHE: ROOM AMENITIES (GROUPED)
    // ==========================================

    public void cacheRoomAmenitiesGrouped(Long roomId, List<RoomAmenityGroupResponse> grouped) {
        String key = RedisKeyPrefix.roomAmenitiesGroupedKey(roomId);
        writeToCache(key, grouped, ROOM_AMENITIES_TTL);
        log.debug("[Redis] Cached {} groups for room ID: {}", grouped.size(), roomId);
    }

    public Optional<List<RoomAmenityGroupResponse>> getRoomAmenitiesGrouped(Long roomId) {
        String key = RedisKeyPrefix.roomAmenitiesGroupedKey(roomId);
        return getFromCache(key, new TypeReference<>() {
        });
    }

    public void deleteRoomAmenitiesGrouped(Long roomId) {
        redisService.delete(RedisKeyPrefix.roomAmenitiesGroupedKey(roomId));
        log.debug("[Redis] Cache invalidated for grouped room amenities, room ID: {}", roomId);
    }

    // ==========================================
    // HELPERS
    // ==========================================

    private void writeToCache(String key, Object value, Duration ttl) {
        try {
            String json = objectMapper.writeValueAsString(value);
            redisService.set(key, json, ttl);
        } catch (JsonProcessingException ex) {
            log.error("[Redis] Failed to serialize for key '{}': {}", key, ex.getMessage(), ex);
        }
    }

    private <T> Optional<T> getFromCache(String key, Class<T> clazz) {
        return redisService.get(key)
                .flatMap(value -> {
                    try {
                        return Optional.ofNullable(objectMapper.readValue(value, clazz));
                    } catch (JsonProcessingException ex) {
                        log.warn("[Redis] Corrupt cache deleted for key '{}': {}", key, ex.getMessage());
                        redisService.delete(key);
                        return Optional.empty();
                    }
                });
    }

    private <T> Optional<T> getFromCache(String key, TypeReference<T> typeReference) {
        return redisService.get(key)
                .flatMap(value -> {
                    try {
                        return Optional.ofNullable(objectMapper.readValue(value, typeReference));
                    } catch (JsonProcessingException ex) {
                        log.warn("[Redis] Corrupt cache deleted for key '{}': {}", key, ex.getMessage());
                        redisService.delete(key);
                        return Optional.empty();
                    }
                });
    }
}
