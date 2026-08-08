package com.room_service.redis;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.room_service.room.dto.room_price.RoomPriceQuoteResponse;
import com.room_service.room.dto.room_price.RoomPriceResponse;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class RoomPriceRedisService {
    private final RedisService redisService;
    private final ObjectMapper objectMapper;

    private static final Duration ROOM_PRICES_TTL = Duration.ofMinutes(10);
    private static final Duration ROOM_PRICE_QUOTE_TTL = Duration.ofMinutes(30);

    // ==========================================
    // CACHE: ROOM PRICES (LIST BY ROOM)
    // ==========================================

    public void cacheRoomPrices(Long roomId, List<RoomPriceResponse> prices) {
        String key = RedisKeyPrefix.roomPricesKey(roomId);
        writeToCache(key, prices, ROOM_PRICES_TTL);
        log.debug("[Redis] Cached {} price overrides for room ID: {}", prices.size(), roomId);
    }

    public Optional<List<RoomPriceResponse>> getRoomPrices(Long roomId) {
        String key = RedisKeyPrefix.roomPricesKey(roomId);
        return getFromCache(key, new TypeReference<>() {
        });
    }

    public void deleteRoomPrices(Long roomId) {
        redisService.delete(RedisKeyPrefix.roomPricesKey(roomId));
        log.debug("[Redis] Cache invalidated for room prices, room ID: {}", roomId);
    }

    // ==========================================
    // CACHE: ROOM PRICE QUOTE (BY ROOM + DATE)
    // ==========================================

    public void cacheRoomPriceQuote(Long roomId, LocalDate date, RoomPriceQuoteResponse quote) {
        String key = RedisKeyPrefix.roomPriceQuoteKey(roomId, date);
        writeToCache(key, quote, ROOM_PRICE_QUOTE_TTL);
        log.debug("[Redis] Cached price quote for room ID: {} on date: {}", roomId, date);
    }

    public Optional<RoomPriceQuoteResponse> getRoomPriceQuote(Long roomId, LocalDate date) {
        String key = RedisKeyPrefix.roomPriceQuoteKey(roomId, date);
        return getFromCache(key, RoomPriceQuoteResponse.class);
    }

    public void deleteRoomPriceQuote(Long roomId, LocalDate date) {
        redisService.delete(RedisKeyPrefix.roomPriceQuoteKey(roomId, date));
        log.debug("[Redis] Cache invalidated for price quote, room ID: {} on date: {}", roomId, date);
    }

    // Invalidate all quotes for a room (when price override changes)
    public void deleteAllRoomPriceQuotes(Long roomId) {
        String pattern = RedisKeyPrefix.ROOM_PRICE_QUOTE + roomId + ":*";
        redisService.deletePattern(pattern);
        log.debug("[Redis] Invalidated all price quotes for room ID: {} (pattern: {})", roomId, pattern);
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
