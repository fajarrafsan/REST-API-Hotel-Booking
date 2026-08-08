package com.room_service.redis;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.room_service.room.dto.availability.RoomAvailabilityResponse;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class RoomAvailabilityRedisService {
    private final RedisService redisService;
    private final ObjectMapper objectMapper;

    private static final Duration ROOM_AVAILABILITY_TTL = Duration.ofMinutes(5);

    // ==========================================
    // CACHE: ROOM AVAILABILITY (BY ROOM + DATE RANGE)
    // ==========================================

    public void cacheRoomAvailability(Long roomId, LocalDate startDate, LocalDate endDate, 
                                      List<RoomAvailabilityResponse> availabilities) {
        String key = RedisKeyPrefix.roomAvailabilityKey(roomId, startDate, endDate);
        writeToCache(key, availabilities, ROOM_AVAILABILITY_TTL);
        log.debug("[Redis] Cached {} availability records for room ID: {} ({} to {})", 
                availabilities.size(), roomId, startDate, endDate);
    }

    public Optional<List<RoomAvailabilityResponse>> getRoomAvailability(Long roomId, 
                                                                         LocalDate startDate, 
                                                                         LocalDate endDate) {
        String key = RedisKeyPrefix.roomAvailabilityKey(roomId, startDate, endDate);
        return getFromCache(key, new TypeReference<>() {
        });
    }

    public void deleteRoomAvailability(Long roomId) {
        String pattern = RedisKeyPrefix.ROOM_AVAILABILITY + roomId + ":*";
        redisService.deletePattern(pattern);
        log.debug("[Redis] Invalidated all availability cache for room ID: {} (pattern: {})", roomId, pattern);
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
