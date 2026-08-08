package com.hotel_service.hotel.services.impl;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hotel_service.exception.BadRequestException;
import com.hotel_service.exception.ResourceNotFoundException;
import com.hotel_service.hotel.dto.request.AssignHotelFacilitiesRequest;
import com.hotel_service.hotel.dto.response.FacilityResponse;
import com.hotel_service.hotel.mapper.FacilityMapper;
import com.hotel_service.hotel.models.Facility;
import com.hotel_service.hotel.models.FacilityStatus;
import com.hotel_service.hotel.models.Hotel;
import com.hotel_service.hotel.models.HotelFacility;
import com.hotel_service.hotel.repository.FacilityRepository;
import com.hotel_service.hotel.repository.HotelFacilityRepository;
import com.hotel_service.hotel.repository.HotelRepository;
import com.hotel_service.hotel.services.inter.HotelFacilityService;
import com.hotel_service.redis.HotelRedisService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class HotelFacilityServiceImpl implements HotelFacilityService {
    private final HotelRepository hotelRepository;
    private final FacilityRepository facilityRepository;
    private final HotelFacilityRepository hotelFacilityRepository;
    private final FacilityMapper facilityMapper;
    private final HotelRedisService hotelRedisService;

    @Override
    @Transactional
    public List<FacilityResponse> assignFacilities(Long hotelId, AssignHotelFacilitiesRequest request) {
        log.info("[HotelService] Attempting to assign facilities to hotel ID: {}", hotelId);

        validateHotelExists(hotelId);
        Hotel hotel = hotelRepository.findById(hotelId)
                .orElseThrow(() -> new ResourceNotFoundException("Hotel not found with id: " + hotelId));

        List<Facility> facilities = validateAndGetActiveFacilities(request);

        recreateHotelFacilities(hotel, facilities);

        hotelRedisService.deleteHotelFacilities(hotelId);

        log.info("[HotelService] Successfully assigned {} facilities to hotel ID: {}", facilities.size(), hotelId);

        return facilities.stream()
                .map(facilityMapper::toResponse)
                .toList();
    }

    @Override
    public List<FacilityResponse> getFacilitiesByHotelId(Long hotelId) {
        log.info("[HotelService] Fetching facilities for hotel ID: {}", hotelId);
        validateHotelExists(hotelId);

        Optional<List<FacilityResponse>> cached = hotelRedisService.getHotelFacilities(hotelId);
        if (cached.isPresent()) {
            log.info("[HotelService] Cache HIT for hotel facilities, hotel ID: {}", hotelId);
            return cached.get();
        }

        log.info("[HotelService] Cache MISS for hotel facilities, hotel ID: {}. Querying DB...", hotelId);

        List<HotelFacility> relations = hotelFacilityRepository.findByHotelId(hotelId);

        if (relations.isEmpty()) {
            hotelRedisService.cacheHotelFacilities(hotelId, List.of());
            return List.of();
        }

        List<Long> facilityIds = relations.stream()
                .map(hf -> hf.getFacility().getId())
                .toList();

        List<FacilityResponse> activeFacilities = facilityRepository.findAllById(facilityIds)
                .stream()
                .filter(facility -> facility.getStatus() == FacilityStatus.ACTIVE)
                .map(facilityMapper::toResponse)
                .toList();

        hotelRedisService.cacheHotelFacilities(hotelId, activeFacilities);
        log.info("[HotelService] Cached {} facilities for hotel ID: {}", activeFacilities.size(), hotelId);

        return activeFacilities;
    }

    @Override
    @Transactional
    public void removeFacilityFromHotel(Long hotelId, Long facilityId) {
        log.info("[HotelService] Attempting to remove facility ID: {} from hotel ID: {}", facilityId, hotelId);

        validateIdsNotNull(hotelId, facilityId);

        HotelFacility relation = hotelFacilityRepository.findByHotelIdAndFacilityId(hotelId, facilityId)
                .orElseThrow(() -> {
                    log.warn(
                            "[HotelService] Removal failed. Relation not found between hotel ID: {} and facility ID: {}",
                            hotelId, facilityId);
                    return new ResourceNotFoundException("Facility relation not found");
                });

        // 3. Hapus relasi dari database
        hotelFacilityRepository.delete(relation);

        hotelRedisService.deleteHotelFacilities(hotelId);

        log.info("[HotelService] Successfully removed facility ID: {} from hotel ID: {}", facilityId, hotelId);
    }

    // ==========================================
    // PRIVATE HELPER METHODS
    // ==========================================

    private void validateHotelExists(Long hotelId) {
        if (hotelId == null) {
            log.error("[HotelService] Failed to assign facilities: hotelId is null");
            throw new IllegalArgumentException("Hotel ID must not be null");
        }

        if (!hotelRepository.existsById(hotelId)) {
            log.warn("[HotelService] Failed to assign facilities. Hotel ID {} not found", hotelId);
            throw new ResourceNotFoundException("Hotel not found with id: " + hotelId);
        }
    }

    private List<Facility> validateAndGetActiveFacilities(AssignHotelFacilitiesRequest request) {
        if (request == null || request.getFacilityIds() == null || request.getFacilityIds().isEmpty()) {
            log.warn("[HotelService] Failed to assign facilities: Request or facility IDs are empty");
            throw new BadRequestException("Facility IDs are required");
        }

        Set<Long> uniqueIds = new HashSet<>(request.getFacilityIds());

        List<Facility> facilities = facilityRepository.findAllById(uniqueIds);

        // Cek jika ada ID fasilitas yang tidak terdaftar di DB
        if (facilities.size() != uniqueIds.size()) {
            log.warn("[HotelService] Assign facilities failed. Requested {} unique IDs, but found only {} in DB",
                    uniqueIds.size(), facilities.size());
            throw new ResourceNotFoundException("One or more facilities not found");
        }

        // Cek jika ada fasilitas yang INACTIVE (Soft Deleted)
        for (Facility facility : facilities) {
            if (facility.getStatus() != FacilityStatus.ACTIVE) {
                log.warn("[HotelService] Assign facilities failed. Facility ID {} ({}) is INACTIVE",
                        facility.getId(), facility.getName());
                throw new BadRequestException("Facility is inactive: " + facility.getName());
            }
        }

        return facilities;
    }

    private void recreateHotelFacilities(Hotel hotel, List<Facility> facilities) {
        log.debug("[HotelService] Clearing existing facilities for hotel ID: {}", hotel.getId());
        hotelFacilityRepository.deleteByHotelId(hotel.getId());

        List<HotelFacility> relations = facilities.stream()
                .map(facility -> HotelFacility.builder()
                        .hotel(hotel)
                        .facility(facility)
                        .build())
                .toList();

        hotelFacilityRepository.saveAll(relations);
        log.debug("[HotelService] Saved {} new hotel-facility relations for hotel ID: {}", relations.size(), hotel.getId());
    }

    private void validateIdsNotNull(Long hotelId, Long facilityId) {
        if (hotelId == null || facilityId == null) {
            log.error("[HotelService] Failed to remove facility: hotelId ({}) or facilityId ({}) is null",
                    hotelId, facilityId);
            throw new IllegalArgumentException("Hotel ID and Facility ID must not be null");
        }
    }
}
