package com.room_service.redis;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.room_service.room.dto.room.RoomResponse;
import com.room_service.room.dto.room_composition.RoomCompositionResponse;
import com.room_service.room.dto.room_image.RoomImageResponse;
import com.room_service.room.dto.room_policy.RefundPolicyResponse;
import com.room_service.room.dto.room_unit.RoomUnitResponse;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class RoomRedisService {

    private final RedisService redisService;
    private final ObjectMapper objectMapper;
    private final StringRedisTemplate stringRedisTemplate;

    private static final Duration ROOM_BY_ID_TTL = Duration.ofMinutes(10);
    private static final Duration ROOMS_BY_HOTEL_TTL = Duration.ofMinutes(5);
    private static final Duration ROOM_IMAGES_TTL = Duration.ofMinutes(10);
    private static final Duration ROOM_UNITS_TTL = Duration.ofMinutes(15);
    private static final Duration ROOM_COMPOSITIONS_TTL = Duration.ofMinutes(30);
    private static final Duration ROOM_REFUND_POLICY_TTL = Duration.ofMinutes(30);

    // ==========================================
    // CACHE: ROOM BY ID
    // ==========================================

    public void cacheRoomById(Long roomId, RoomResponse response) {
        String key = RedisKeyPrefix.roomByIdKey(roomId);
        writeToCache(key, response, ROOM_BY_ID_TTL);
        log.info("[Redis] Cached room ID: {} with key: '{}'", roomId, key);
    }

    public Optional<RoomResponse> getRoomById(Long roomId) {
        String key = RedisKeyPrefix.roomByIdKey(roomId);
        Optional<RoomResponse> response = getFromCache(key, RoomResponse.class);
        response.ifPresent(r -> log.info("[Redis] Cache hit for room ID: {}", roomId));
        return response;
    }

    public void deleteRoomById(Long roomId) {
        redisService.delete(RedisKeyPrefix.roomByIdKey(roomId));
        log.info("[Redis] Cache invalidated for room ID: {}", roomId);
    }

    // ==========================================
    // CACHE: ROOMS BY HOTEL ID (LIST)
    // ==========================================

    public void cacheRoomsByHotelId(Long hotelId, List<RoomResponse> rooms) {
        String key = RedisKeyPrefix.roomsByHotelIdKey(hotelId);
        writeToCache(key, rooms, ROOMS_BY_HOTEL_TTL);
        log.info("[Redis] Cached {} rooms for hotel ID: {}", rooms.size(), hotelId);
    }

    public Optional<List<RoomResponse>> getRoomsByHotelId(Long hotelId) {
        String key = RedisKeyPrefix.roomsByHotelIdKey(hotelId);
        Optional<List<RoomResponse>> rooms = getFromCache(key, new TypeReference<>() {
        });
        rooms.ifPresent(r -> log.info("[Redis] Cache hit for rooms hotel ID: {}", hotelId));
        return rooms;
    }

    public void deleteRoomsByHotelId(Long hotelId) {
        redisService.delete(RedisKeyPrefix.roomsByHotelIdKey(hotelId));
        log.info("[Redis] Cache invalidated for rooms hotel ID: {}", hotelId);
    }

    // ==========================================
    // CACHE: ROOM IMAGES
    // ==========================================

    public void cacheRoomImages(Long roomId, List<RoomImageResponse> images) {
        String key = RedisKeyPrefix.roomImagesKey(roomId);
        writeToCache(key, images, ROOM_IMAGES_TTL);
        log.info("[Redis] Cached {} images for room ID: {}", images.size(), roomId);
    }

    public Optional<List<RoomImageResponse>> getRoomImages(Long roomId) {
        String key = RedisKeyPrefix.roomImagesKey(roomId);
        Optional<List<RoomImageResponse>> images = getFromCache(key, new TypeReference<>() {
        });
        images.ifPresent(i -> log.info("[Redis] Cache hit for room images, room ID: {}", roomId));
        return images;
    }

    public void deleteRoomImages(Long roomId) {
        redisService.delete(RedisKeyPrefix.roomImagesKey(roomId));
        log.info("[Redis] Cache invalidated for room images, room ID: {}", roomId);
    }

    // ==========================================
    // CACHE: ROOM UNITS (LIST)
    // ==========================================

    public void cacheRoomUnits(Long roomId, List<RoomUnitResponse> units) {
        String key = RedisKeyPrefix.roomUnitsKey(roomId);
        writeToCache(key, units, ROOM_UNITS_TTL);
        log.debug("[Redis] Cached {} units for room ID: {}", units.size(), roomId);
    }

    public Optional<List<RoomUnitResponse>> getRoomUnits(Long roomId) {
        String key = RedisKeyPrefix.roomUnitsKey(roomId);
        return getFromCache(key, new TypeReference<>() {
        });
    }

    public void deleteRoomUnits(Long roomId) {
        redisService.delete(RedisKeyPrefix.roomUnitsKey(roomId));
        log.debug("[Redis] Cache invalidated for room units, room ID: {}", roomId);
    }

    // ==========================================
    // CACHE: ROOM COMPOSITIONS (LIST)
    // ==========================================

    public void cacheRoomCompositions(Long roomId, List<RoomCompositionResponse> compositions) {
        String key = RedisKeyPrefix.roomCompositionsKey(roomId);
        writeToCache(key, compositions, ROOM_COMPOSITIONS_TTL);
        log.debug("[Redis] Cached {} compositions for room ID: {}", compositions.size(), roomId);
    }

    public Optional<List<RoomCompositionResponse>> getRoomCompositions(Long roomId) {
        String key = RedisKeyPrefix.roomCompositionsKey(roomId);
        return getFromCache(key, new TypeReference<>() {
        });
    }

    public void deleteRoomCompositions(Long roomId) {
        redisService.delete(RedisKeyPrefix.roomCompositionsKey(roomId));
        log.debug("[Redis] Cache invalidated for room compositions, room ID: {}", roomId);
    }

    // ==========================================
    // CACHE: ROOM REFUND POLICY
    // ==========================================

    public void cacheRefundPolicy(Long roomId, RefundPolicyResponse response) {
        String key = RedisKeyPrefix.roomRefundPolicyKey(roomId);
        writeToCache(key, response, ROOM_REFUND_POLICY_TTL);
        log.debug("[Redis] Cached refund policy for room ID: {}", roomId);
    }

    public Optional<RefundPolicyResponse> getRefundPolicy(Long roomId) {
        String key = RedisKeyPrefix.roomRefundPolicyKey(roomId);
        return getFromCache(key, RefundPolicyResponse.class);
    }

    public void deleteRefundPolicy(Long roomId) {
        redisService.delete(RedisKeyPrefix.roomRefundPolicyKey(roomId));
        log.debug("[Redis] Cache invalidated for refund policy, room ID: {}", roomId);
    }

    // ==========================================
    // INVALIDATE ALL ROOM CACHE
    // ==========================================

    public void deleteAllRoomCache() {
        deleteByPattern(RedisKeyPrefix.ROOM_BY_ID + "*");
        deleteByPattern(RedisKeyPrefix.ROOMS_BY_HOTEL + "*");
        deleteByPattern(RedisKeyPrefix.ROOM_IMAGES + "*");
        deleteByPattern(RedisKeyPrefix.ROOM_REFUND_POLICY + "*");
        log.info("[Redis] All room cache cleared");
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

    private void deleteByPattern(String pattern) {
        stringRedisTemplate.execute((org.springframework.data.redis.core.RedisCallback<Object>) connection -> {
            ScanOptions scanOptions = ScanOptions.scanOptions().match(pattern).count(100).build();
            try (var cursor = connection.keyCommands().scan(scanOptions)) {
                while (cursor.hasNext()) {
                    connection.keyCommands().del(cursor.next());
                }
            }
            return null;
        });
    }
}