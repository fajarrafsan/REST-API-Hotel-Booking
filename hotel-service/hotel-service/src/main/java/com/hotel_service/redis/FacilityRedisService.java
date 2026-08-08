package com.hotel_service.redis;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hotel_service.hotel.dto.response.FacilityResponse;

import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class FacilityRedisService {
    private final RedisService redisService;
    private final ObjectMapper objectMapper;

    private static final Duration FACILITIES_ALL_TTL = Duration.ofMinutes(30);
    private static final Duration FACILITY_BY_ID_TTL = Duration.ofMinutes(10);

    @SneakyThrows
    public void cacheAllFacilities(List<FacilityResponse> facilities) {
        String key = RedisKeyPrefix.facilitiesAllKey();
        String value = objectMapper.writeValueAsString(facilities);
        redisService.set(key, value, FACILITIES_ALL_TTL);
        log.debug("[Redis] Cached {} facilities (all)", facilities.size());
    }

    public Optional<List<FacilityResponse>> getAllFacilities() {
        String key = RedisKeyPrefix.facilitiesAllKey();
        return redisService.get(key)
                .flatMap(value -> {
                    try {
                        List<FacilityResponse> facilities = objectMapper.readValue(
                                value, new TypeReference<List<FacilityResponse>>() {
                                });
                        log.debug("[Redis] Cache HIT for all facilities");
                        return Optional.ofNullable(facilities);
                    } catch (Exception ex) {
                        log.warn("[Redis] Failed to deserialize facilities cache: {}. Deleting.", ex.getMessage());
                        redisService.delete(key);
                        return Optional.empty();
                    }
                });
    }

    public void deleteAllFacilities() {
        redisService.delete(RedisKeyPrefix.facilitiesAllKey());
        log.debug("[Redis] Cache invalidated for all facilities");
    }

    // ==========================================
    // CACHE: FACILITY BY ID
    // ==========================================

    @SneakyThrows
    public void cacheFacilityById(Long facilityId, FacilityResponse response) {
        String key = RedisKeyPrefix.facilityByIdKey(facilityId);
        String value = objectMapper.writeValueAsString(response);
        redisService.set(key, value, FACILITY_BY_ID_TTL);
        log.debug("[Redis] Cached facility ID: {} with key: '{}'", facilityId, key);
    }

    public Optional<FacilityResponse> getFacilityById(Long facilityId) {
        String key = RedisKeyPrefix.facilityByIdKey(facilityId);
        return redisService.get(key)
                .flatMap(value -> {
                    try {
                        FacilityResponse facility = objectMapper.readValue(value, FacilityResponse.class);
                        log.debug("[Redis] Cache HIT for facility ID: {}", facilityId);
                        return Optional.ofNullable(facility);
                    } catch (Exception ex) {
                        log.warn("[Redis] Failed to deserialize facility ID {}: {}. Deleting.", facilityId, ex.getMessage());
                        redisService.delete(key);
                        return Optional.empty();
                    }
                });
    }

    public void deleteFacilityById(Long facilityId) {
        redisService.delete(RedisKeyPrefix.facilityByIdKey(facilityId));
        log.debug("[Redis] Cache invalidated for facility ID: {}", facilityId);
    }
}
