package com.room_service.room.service.room_amenity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.room_service.exception.BadRequestException;
import com.room_service.exception.ResourceNotFoundException;
import com.room_service.redis.AmenityRedisService;
import com.room_service.room.dto.amenity.AmenityResponse;
import com.room_service.room.dto.amenity.AssignRoomAmenitiesRequest;
import com.room_service.room.dto.amenity.RoomAmenityGroupResponse;
import com.room_service.room.dto.amenity.RoomAmenityResponse;
import com.room_service.room.mapper.AmenityMapper;
import com.room_service.room.mapper.RoomAmenityMapper;
import com.room_service.room.model.amenity.Amenity;
import com.room_service.room.model.amenity.AmenityGroup;
import com.room_service.room.model.amenity.AmenityStatus;
import com.room_service.room.model.room.Room;
import com.room_service.room.model.room.RoomStatus;
import com.room_service.room.model.room_amenity.RoomAmenity;
import com.room_service.room.repository.AmenityRepository;
import com.room_service.room.repository.RoomAmenityRepository;
import com.room_service.room.repository.RoomRepository;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RoomAmenityServiceImpl implements RoomAmenityService {

    private final RoomRepository roomRepository;
    private final AmenityRepository amenityRepository;
    private final RoomAmenityRepository roomAmenityRepository;
    private final RoomAmenityMapper roomAmenityMapper;
    private final AmenityRedisService amenityRedisService;

    @Override
    @Transactional
    public List<RoomAmenityResponse> assign(Long roomId, AssignRoomAmenitiesRequest request) {
        Room room = validateRoom(roomId);

        if (request == null || request.getAmenityIds() == null || request.getAmenityIds().isEmpty()) {
            throw new BadRequestException("Amenity IDs are required");
        }

        log.info("[RoomAmenityService] Assigning {} amenities to room ID: {}", request.getAmenityIds().size(), roomId);

        List<Long> uniqueIds = request.getAmenityIds().stream().distinct().toList();
        List<Amenity> amenities = loadActiveAmenities(uniqueIds);

        int order = nextDisplayOrder(roomId);
        List<RoomAmenity> toSave = new ArrayList<>();

        for (Amenity amenity : amenities) {
            if (roomAmenityRepository.existsByRoom_IdAndAmenity_Id(roomId, amenity.getId())) {
                continue;
            }

            toSave.add(
                    RoomAmenity.builder()
                            .room(room)
                            .amenity(amenity)
                            .displayOrder(order++)
                            .build()
            );
        }

        roomAmenityRepository.saveAll(toSave);
        evictRoomAmenityCache(roomId);

        log.info("[RoomAmenityService] Successfully assigned {} amenities to room ID: {}", toSave.size(), roomId);

        return findByRoomOrdered(roomId);
    }

    @Override
    @Transactional
    public List<RoomAmenityResponse> replace(Long roomId, AssignRoomAmenitiesRequest request) {
        Room room = validateRoom(roomId);

        if (request == null || request.getAmenityIds() == null || request.getAmenityIds().isEmpty()) {
            throw new BadRequestException("Amenity IDs are required");
        }

        log.info("[RoomAmenityService] Replacing amenities for room ID: {}", roomId);

        List<Long> uniqueIds = request.getAmenityIds().stream().distinct().toList();
        List<Amenity> amenities = loadActiveAmenities(uniqueIds);

        roomAmenityRepository.deleteByRoom_Id(roomId);
        roomAmenityRepository.flush();

        List<RoomAmenity> relations = new ArrayList<>();
        int order = 1;
        for (Amenity amenity : amenities) {
            relations.add(
                    RoomAmenity.builder()
                            .room(room)
                            .amenity(amenity)
                            .displayOrder(order++)
                            .build()
            );
        }

        roomAmenityRepository.saveAll(relations);
        evictRoomAmenityCache(roomId);

        log.info("[RoomAmenityService] Successfully replaced amenities for room ID: {}", roomId);

        return findByRoomOrdered(roomId);
    }

    @Override
    public List<RoomAmenityResponse> getByRoomId(Long roomId) {
        validateRoom(roomId);

        return amenityRedisService.getRoomAmenities(roomId)
                .orElseGet(() -> {
                    log.debug("[RoomAmenityService] Cache MISS for room amenities, room ID: {}", roomId);
                    List<RoomAmenityResponse> amenities = findByRoomOrdered(roomId);
                    amenityRedisService.cacheRoomAmenities(roomId, amenities);
                    return amenities;
                });
    }

    @Override
    public List<RoomAmenityResponse> getTopByRoomId(Long roomId) {
        validateRoom(roomId);

        return amenityRedisService.getRoomAmenitiesTop(roomId)
                .orElseGet(() -> {
                    log.debug("[RoomAmenityService] Cache MISS for top room amenities, room ID: {}", roomId);
                    List<RoomAmenityResponse> top = roomAmenityRepository
                            .findByRoom_IdOrderByAmenity_AmenityGroupAscAmenity_DisplayOrderAsc(roomId)
                            .stream()
                            .filter(rel -> rel.getAmenity().getAmenityGroup() == AmenityGroup.TOP)
                            .map(roomAmenityMapper::toResponse)
                            .toList();
                    amenityRedisService.cacheRoomAmenitiesTop(roomId, top);
                    return top;
                });
    }

    @Override
    public List<RoomAmenityGroupResponse> getGroupedByRoomId(Long roomId) {
        validateRoom(roomId);

        return amenityRedisService.getRoomAmenitiesGrouped(roomId)
                .orElseGet(() -> {
                    log.debug("[RoomAmenityService] Cache MISS for grouped room amenities, room ID: {}", roomId);

                    List<RoomAmenityResponse> amenities = roomAmenityRepository
                            .findByRoom_IdOrderByAmenity_AmenityGroupAscAmenity_DisplayOrderAsc(roomId)
                            .stream()
                            .map(roomAmenityMapper::toResponse)
                            .toList();

                    Map<AmenityGroup, List<RoomAmenityResponse>> grouped = amenities.stream()
                            .filter(item -> item.getAmenityGroup() != AmenityGroup.TOP)
                            .collect(Collectors.groupingBy(
                                    RoomAmenityResponse::getAmenityGroup,
                                    LinkedHashMap::new,
                                    Collectors.toList()
                            ));

                    List<RoomAmenityGroupResponse> result = grouped.entrySet().stream()
                            .map(e -> RoomAmenityGroupResponse.builder()
                                    .amenityGroup(e.getKey())
                                    .items(e.getValue())
                                    .build())
                            .toList();

                    amenityRedisService.cacheRoomAmenitiesGrouped(roomId, result);
                    return result;
                });
    }

    @Override
    @Transactional
    public void remove(Long roomId, Long amenityId) {
        log.info("[RoomAmenityService] Removing amenity ID: {} from room ID: {}", amenityId, roomId);

        validateRoom(roomId);

        if (!roomAmenityRepository.existsByRoom_IdAndAmenity_Id(roomId, amenityId)) {
            throw new ResourceNotFoundException("Room amenity relation not found");
        }

        roomAmenityRepository.deleteByRoom_IdAndAmenity_Id(roomId, amenityId);
        evictRoomAmenityCache(roomId);

        log.info("[RoomAmenityService] Successfully removed amenity ID: {} from room ID: {}", amenityId, roomId);
    }

    // ===================================================================================
    // PRIVATE HELPER METHODS (Murni Logika Bisnis & Database)
    // ===================================================================================

    private List<RoomAmenityResponse> findByRoomOrdered(Long roomId) {
        return roomAmenityRepository.findByRoom_IdOrderByDisplayOrderAsc(roomId)
                .stream()
                .map(roomAmenityMapper::toResponse)
                .toList();
    }

    private int nextDisplayOrder(Long roomId) {
        List<RoomAmenity> relations = roomAmenityRepository.findByRoom_IdOrderByDisplayOrderAsc(roomId);
        return relations.isEmpty() ? 1 : relations.get(relations.size() - 1).getDisplayOrder() + 1;
    }

    private Room validateRoom(Long roomId) {
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found with id: " + roomId));

        if (room.getStatus() == RoomStatus.DELETED) {
            throw new ResourceNotFoundException("Room not found with id: " + roomId);
        }

        return room;
    }

    private List<Amenity> loadActiveAmenities(List<Long> amenityIds) {
        List<Amenity> amenities = amenityRepository.findAllById(amenityIds);

        if (amenities.size() != amenityIds.size()) {
            throw new ResourceNotFoundException("One or more amenities not found");
        }

        for (Amenity amenity : amenities) {
            if (amenity.getStatus() != AmenityStatus.ACTIVE) {
                throw new BadRequestException("Amenity is inactive: " + amenity.getName());
            }
        }

        return amenities;
    }

    private void evictRoomAmenityCache(Long roomId) {
        amenityRedisService.deleteRoomAmenities(roomId);
        amenityRedisService.deleteRoomAmenitiesTop(roomId);
        amenityRedisService.deleteRoomAmenitiesGrouped(roomId);
    }
}
