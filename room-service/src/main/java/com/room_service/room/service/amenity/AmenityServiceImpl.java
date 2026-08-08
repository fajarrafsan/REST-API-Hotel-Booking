package com.room_service.room.service.amenity;

import java.util.Arrays;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.room_service.exception.BadRequestException;
import com.room_service.exception.ResourceNotFoundException;
import com.room_service.redis.AmenityRedisService;
import com.room_service.room.dto.amenity.AmenityGroupResponse;
import com.room_service.room.dto.amenity.AmenityResponse;
import com.room_service.room.dto.amenity.CreateAmenityRequest;
import com.room_service.room.dto.amenity.UpdateAmenityRequest;
import com.room_service.room.mapper.AmenityMapper;
import com.room_service.room.model.amenity.Amenity;
import com.room_service.room.model.amenity.AmenityGroup;
import com.room_service.room.model.amenity.AmenityStatus;
import com.room_service.room.repository.AmenityRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AmenityServiceImpl implements AmenityService {

    private final AmenityRepository amenityRepository;
    private final AmenityMapper amenityMapper;
    private final AmenityRedisService amenityRedisService;

    @Override
    @Transactional
    public AmenityResponse create(CreateAmenityRequest request) {
        log.info("[AmenityService] Creating amenity: {}", request.getName());

        validateNameNotTaken(request.getName(), null);

        if (request.getDisplayOrder() == null) {
            // Auto-assign ke posisi paling belakang (+1)
            int maxOrder = amenityRepository.findMaxDisplayOrderByAmenityGroup(request.getAmenityGroup());
            request.setDisplayOrder(maxOrder + 1);
            log.info("[AmenityService] Auto-assigned displayOrder: {} for group: {}", request.getDisplayOrder(),
                    request.getAmenityGroup());
        } else {
            // Auto-shift data lama yang >= target displayOrder (+1)
            amenityRepository.shiftDisplayOrderUp(request.getAmenityGroup(), request.getDisplayOrder());
            log.info("[AmenityService] Shifted existing displayOrder >= {} for group: {}", request.getDisplayOrder(),
                    request.getAmenityGroup());
        }

        Amenity saved = amenityRepository.save(amenityMapper.toEntity(request));
        evictCache(saved.getId());

        log.info("[AmenityService] Created amenity ID: {}", saved.getId());
        return amenityMapper.toResponse(saved);
    }

    @Override
    public List<AmenityResponse> getAll() {
        return amenityRedisService.getAllAmenities()
                .orElseGet(() -> {
                    log.debug("[AmenityService] Cache MISS for all amenities, querying DB");
                    List<AmenityResponse> amenities = amenityRepository
                            .findByStatusOrderByAmenityGroupAscDisplayOrderAsc(AmenityStatus.ACTIVE)
                            .stream()
                            .map(amenityMapper::toResponse)
                            .toList();
                    amenityRedisService.cacheAllAmenities(amenities);
                    return amenities;
                });
    }

    @Override
    public List<AmenityResponse> getTop() {
        return amenityRedisService.getTopAmenities()
                .orElseGet(() -> {
                    log.debug("[AmenityService] Cache MISS for top amenities, querying DB");
                    List<AmenityResponse> amenities = amenityRepository
                            .findByStatusAndAmenityGroupOrderByDisplayOrderAsc(AmenityStatus.ACTIVE, AmenityGroup.TOP)
                            .stream()
                            .map(amenityMapper::toResponse)
                            .toList();
                    amenityRedisService.cacheTopAmenities(amenities);
                    return amenities;
                });
    }

    @Override
    public List<AmenityGroupResponse> getGrouped() {
        return amenityRedisService.getGroupedAmenities()
                .orElseGet(() -> {
                    log.debug("[AmenityService] Cache MISS for grouped amenities, querying DB");
                    List<AmenityGroupResponse> grouped = Arrays.stream(AmenityGroup.values())
                            .filter(group -> group != AmenityGroup.TOP)
                            .map(group -> AmenityGroupResponse.builder()
                                    .amenityGroup(group)
                                    .amenities(amenityRepository
                                            .findByStatusAndAmenityGroupOrderByDisplayOrderAsc(
                                                    AmenityStatus.ACTIVE, group)
                                            .stream()
                                            .map(amenityMapper::toResponse)
                                            .toList())
                                    .build())
                            .filter(group -> group.getAmenities() != null && !group.getAmenities().isEmpty())
                            .toList();
                    amenityRedisService.cacheGroupedAmenities(grouped);
                    return grouped;
                });
    }

    @Override
    public AmenityResponse getById(Long id) {
        return amenityRedisService.getAmenityById(id)
                .orElseGet(() -> {
                    log.debug("[AmenityService] Cache MISS for amenity ID: {}, querying DB", id);
                    AmenityResponse response = amenityMapper.toResponse(findActiveAmenityOrThrow(id));
                    amenityRedisService.cacheAmenityById(id, response);
                    return response;
                });
    }

    @Override
    @Transactional
    public AmenityResponse update(Long id, UpdateAmenityRequest request) {
        log.info("[AmenityService] Updating amenity ID: {}", id);

        Amenity amenity = findAmenityOrThrow(id, "Update");
        applyUpdates(amenity, request);
        amenityRepository.save(amenity);

        evictCache(id);
        log.info("[AmenityService] Updated amenity ID: {}", id);

        return amenityMapper.toResponse(amenity);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        log.info("[AmenityService] Soft-deleting amenity ID: {}", id);

        Amenity amenity = findAmenityOrThrow(id, "Delete");
        amenity.setStatus(AmenityStatus.INACTIVE);
        amenityRepository.save(amenity);

        evictCache(id);
        log.info("[AmenityService] Soft-deleted amenity ID: {}", id);
    }

    // ===================================================================================
    // PRIVATE HELPER METHODS (Murni Logika Bisnis & Database)
    // ===================================================================================

    private Amenity findAmenityOrThrow(Long id, String action) {
        return amenityRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("[AmenityService] {} failed: amenity not found with ID: {}", action, id);
                    return new ResourceNotFoundException("Amenity not found with id: " + id);
                });
    }

    private Amenity findActiveAmenityOrThrow(Long id) {
        Amenity amenity = findAmenityOrThrow(id, "Fetch");
        if (amenity.getStatus() == AmenityStatus.INACTIVE) {
            log.warn("[AmenityService] Fetch failed: amenity ID {} is INACTIVE", id);
            throw new ResourceNotFoundException("Amenity not found with id: " + id);
        }
        return amenity;
    }

    private void validateNameNotTaken(String name, Long excludingId) {
        boolean nameExists = amenityRepository.existsByNameIgnoreCase(name);
        if (nameExists) {
            log.warn("[AmenityService] Name conflict: '{}' already exists", name);
            throw new BadRequestException("Amenity name already exists");
        }
    }

    private void applyUpdates(Amenity amenity, UpdateAmenityRequest request) {
        if (request.getName() != null && !request.getName().isBlank()
                && !amenity.getName().equalsIgnoreCase(request.getName())) {
            validateNameNotTaken(request.getName(), amenity.getId());
            amenity.setName(request.getName());
        }
        if (request.getIcon() != null) {
            amenity.setIcon(request.getIcon());
        }
        if (request.getDescription() != null) {
            amenity.setDescription(request.getDescription());
        }
        if (request.getStatus() != null) {
            amenity.setStatus(request.getStatus());
        }

        AmenityGroup targetGroup = request.getAmenityGroup() != null ? request.getAmenityGroup()
                : amenity.getAmenityGroup();
        boolean groupChanged = request.getAmenityGroup() != null
                && request.getAmenityGroup() != amenity.getAmenityGroup();
        boolean orderChanged = request.getDisplayOrder() != null
                && !request.getDisplayOrder().equals(amenity.getDisplayOrder());

        if (groupChanged || orderChanged) {
            if (request.getDisplayOrder() != null) {
                amenityRepository.shiftDisplayOrderUp(targetGroup, request.getDisplayOrder());
                amenity.setDisplayOrder(request.getDisplayOrder());
            } else if (groupChanged) {
                int maxOrder = amenityRepository.findMaxDisplayOrderByAmenityGroup(targetGroup);
                amenity.setDisplayOrder(maxOrder + 1);
            }
            amenity.setAmenityGroup(targetGroup);
        }
    }

    private void evictCache(Long id) {
        amenityRedisService.deleteAllAmenities();
        amenityRedisService.deleteAmenityById(id);
        amenityRedisService.deleteTopAmenities();
        amenityRedisService.deleteGroupedAmenities();
    }
}