package com.hotel_service.hotel.services.impl;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hotel_service.exception.BadRequestException;
import com.hotel_service.exception.ResourceNotFoundException;
import com.hotel_service.hotel.dto.request.CreateFacilityRequest;
import com.hotel_service.hotel.dto.request.UpdateFacilityRequest;
import com.hotel_service.hotel.dto.response.FacilityResponse;
import com.hotel_service.hotel.mapper.FacilityMapper;
import com.hotel_service.hotel.models.Facility;
import com.hotel_service.hotel.models.FacilityStatus;
import com.hotel_service.hotel.repository.FacilityRepository;
import com.hotel_service.hotel.services.inter.FacilityService;
import com.hotel_service.redis.FacilityRedisService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true) 
public class FacilityServiceImpl implements FacilityService {

    private final FacilityRepository facilityRepository;
    private final FacilityMapper facilityMapper;
    private final FacilityRedisService facilityRedisService;

    @Override
    @Transactional // Akses write khusus untuk proses pembuatan data baru
    public FacilityResponse create(CreateFacilityRequest request) {
        log.info("[FacilityService] Attempting to create new facility with name: {}", request.getName());

        if (facilityRepository.existsByNameIgnoreCase(request.getName())) {
            log.warn("[FacilityService] Creation failed. Facility name '{}' already exists", request.getName());
            throw new BadRequestException("Facility name already exists");
        }

        Facility facility = facilityMapper.toEntity(request);
        Facility saved = facilityRepository.save(facility);

        facilityRedisService.deleteAllFacilities();
        facilityRedisService.deleteFacilityById(saved.getId());
        log.info("[FacilityService] Successfully created facility. Assigned ID: {}, Name: {}", saved.getId(), saved.getName());

        return facilityMapper.toResponse(saved);
    }

    @Override
    public List<FacilityResponse> getAll() {
        log.info("[FacilityService] Fetching all facilities");

        Optional<List<FacilityResponse>> cached = facilityRedisService.getAllFacilities();
        if (cached.isPresent()) {
            log.info("[FacilityService] Cache HIT for all facilities");
            return cached.get();
        }

        log.info("[FacilityService] Cache MISS for all facilities. Querying DB...");
        List<FacilityResponse> facilities = facilityRepository.findAll()
                .stream()
                .map(facilityMapper::toResponse)
                .toList();

        facilityRedisService.cacheAllFacilities(facilities);
        log.info("[FacilityService] Successfully retrieved {} facilities", facilities.size());

        return facilities;
    }

    @Override
    public List<FacilityResponse> getAllActive() {
        List<FacilityResponse> active = getAll().stream()
                .filter(facility -> facility.getStatus() == FacilityStatus.ACTIVE)
                .toList();
        log.info("[FacilityService] Returning {} ACTIVE facilities for public catalog", active.size());
        return active;
    }

    @Override
    public FacilityResponse getById(Long id) {
        log.info("[FacilityService] Fetching facility with ID: {}", id);

        Optional<FacilityResponse> cached = facilityRedisService.getFacilityById(id);
        if (cached.isPresent()) {
            log.info("[FacilityService] Cache HIT for facility ID: {}", id);
            return cached.get();
        }

        log.info("[FacilityService] Cache MISS for facility ID: {}. Querying DB...", id);
        Facility facility = findFacilityById(id);
        FacilityResponse response = facilityMapper.toResponse(facility);

        facilityRedisService.cacheFacilityById(id, response);

        log.info("[FacilityService] Successfully retrieved facility: '{}' (ID: {})", facility.getName(), id);
        return response;
    }

    @Override
    @Transactional 
    public FacilityResponse update(Long id, UpdateFacilityRequest request) {
        log.info("[FacilityService] Attempting to update facility with ID: {}", id);

        Facility facility = findFacilityById(id);
        validateUniqueNameIfChanged(facility, request.getName());

        facilityMapper.updateEntity(facility, request); 

        Facility saved = facilityRepository.save(facility);
        facilityRedisService.deleteAllFacilities();
        facilityRedisService.deleteFacilityById(saved.getId());

        log.info("[FacilityService] Successfully updated facility with ID: {}", saved.getId());
        return facilityMapper.toResponse(saved);
    }

    @Override
    @Transactional 
    public void delete(Long id) {
        log.info("[FacilityService] Attempting to soft-delete facility with ID: {}", id);

        Facility facility = findFacilityById(id);

        if (facility.getStatus() == FacilityStatus.INACTIVE) {
            log.warn("[FacilityService] Facility with ID: {} is already INACTIVE. No action taken.", id);
            return;
        }

        facility.setStatus(FacilityStatus.INACTIVE);
        facilityRepository.save(facility);

        facilityRedisService.deleteAllFacilities();
        facilityRedisService.deleteFacilityById(id);
        log.info("[FacilityService] Successfully soft-deleted facility with ID: {}. Status set to INACTIVE", id);
    }

    // ==========================================
    // PRIVATE HELPER METHODS
    // ==========================================

    private Facility findFacilityById(Long id) {
        if (id == null) {
            log.error("[FacilityService] Failed to locate facility: ID is null");
            throw new IllegalArgumentException("Facility ID must not be null");
        }

        return facilityRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("[FacilityService] Facility search failed. ID {} not found", id);
                    return new ResourceNotFoundException("Facility not found with id: " + id);
                });
    }

    private void validateUniqueNameIfChanged(Facility currentFacility, String newName) {
        if (newName != null && !newName.isBlank()) {
            boolean isNameChanged = !currentFacility.getName().equalsIgnoreCase(newName);

            if (isNameChanged && facilityRepository.existsByNameIgnoreCase(newName)) {
                log.warn("[FacilityService] Validation failed. New facility name '{}' already exists", newName);
                throw new BadRequestException("Facility name already exists");
            }
        }
    }
}