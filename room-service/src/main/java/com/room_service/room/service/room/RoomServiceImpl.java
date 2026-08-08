package com.room_service.room.service.room;

import java.util.List;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.room_service.exception.BadRequestException;
import com.room_service.exception.ResourceNotFoundException;
import com.room_service.redis.RoomRedisService;
import com.room_service.room.client.HotelClient;
import com.room_service.room.client.HotelSummaryResponse;
import com.room_service.room.dto.room.CreateRoomRequest;
import com.room_service.room.dto.room.RoomResponse;
import com.room_service.room.dto.room.UpdateRoomRequest;
import com.room_service.room.mapper.RoomMapper;
import com.room_service.room.model.room.Room;
import com.room_service.room.model.room.RoomStatus;
import com.room_service.room.repository.RoomRepository;
import com.room_service.room.repository.RoomSpecification;
import com.room_service.room.service.room_policy.RoomPolicyService;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RoomServiceImpl implements RoomService {
    private final RoomRepository roomRepository;
    private final RoomMapper roomMapper;
    private final HotelClient hotelClient;
    private final RoomRedisService roomRedisService;
    private final RoomPolicyService roomPolicyService;

    @Override
    @Transactional
    public RoomResponse createRoom(Long hotelId, CreateRoomRequest request) {
        log.info("[RoomService] Creating room number '{}' for hotel ID: {}", request.getRoomName(), hotelId);

        HotelSummaryResponse hotel = fetchHotelSummaryOrThrow(hotelId);

        if (roomRepository.existsByHotelIdAndRoomNameIgnoreCaseAndStatusNot(hotelId, request.getRoomName(),
                RoomStatus.DELETED)) {
            log.warn("[RoomService] Create room failed. Room number '{}' already exists for hotel ID: {}",
                    request.getRoomName(), hotelId);
            throw new BadRequestException("Room number already exists for this hotel");
        }

        Room room = roomMapper.toEntity(hotelId, request);
        Room saved;

        try {
            saved = roomRepository.save(room);
        } catch (DataIntegrityViolationException e) {
            log.warn("[RoomService] Create room failed. Room number '{}' already exists for hotel ID: {}",
                    request.getRoomName(), hotelId);
            throw new BadRequestException("Room number already exists for this hotel");
        }
        log.info("[RoomService] Successfully created room ID: {} for hotel ID: {}", saved.getId(), hotelId);

        roomRedisService.deleteRoomsByHotelId(hotelId);
        log.debug("[RoomService] Cleared room cache in Redis for hotel ID: {}", hotelId);

        return roomMapper.toResponse(saved, hotel);
    }

    @Override
    public List<RoomResponse> getRoomsByHotelId(Long hotelId) {
        log.info("[RoomService] Fetching rooms for hotel ID: {}", hotelId);

        Optional<List<RoomResponse>> cached = roomRedisService.getRoomsByHotelId(hotelId);
        if (cached.isPresent()) {
            log.debug("[RoomService] Cache HIT for rooms hotel ID: {}", hotelId);
            return cached.get();
        }

        log.info("[RoomService] Cache MISS for rooms hotel ID: {}. Querying database...", hotelId);

        HotelSummaryResponse hotel = fetchHotelSummaryOrThrow(hotelId);

        log.debug("[RoomService] Querying rooms from database for hotel ID: {}", hotelId);
        List<RoomResponse> rooms = roomRepository
                .findByHotelIdAndStatusNotOrderByCreatedAtDesc(hotelId, RoomStatus.DELETED)
                .stream()
                .map(room -> roomMapper.toResponse(room, hotel))
                .toList();

        log.info("[RoomService] Successfully retrieved {} rooms for hotel ID: {}", rooms.size(), hotelId);

        roomRedisService.cacheRoomsByHotelId(hotelId, rooms);
        log.debug("[RoomService] Cached {} rooms in Redis for hotel ID: {}", rooms.size(), hotelId);

        return rooms;
    }

    @Override
    public RoomResponse getRoomById(Long roomId) {
        log.info("[RoomService] Fetching room details for room ID: {}", roomId);

        Optional<RoomResponse> cached = roomRedisService.getRoomById(roomId);
        if (cached.isPresent()) {
            log.debug("[RoomService] Cache HIT for room ID: {}", roomId);
            return cached.get();
        }

        log.info("[RoomService] Cache MISS for room ID: {}. Querying database...", roomId);

        Room room = getActiveRoomById(roomId);
        HotelSummaryResponse hotel = fetchHotelSummaryQuietly(room.getHotelId());

        RoomResponse response = roomMapper.toResponse(room, hotel);
        response.setPolicies(roomPolicyService.getGroupedByRoomId(roomId));
        log.info("[RoomService] Successfully retrieved room ID: {} (Hotel ID: {})", roomId, room.getHotelId());

        roomRedisService.cacheRoomById(roomId, response);
        log.debug("[RoomService] Cached room details in Redis for room ID: {}", roomId);

        return response;
    }

    @Override
    @Transactional
    public RoomResponse updateRoom(Long roomId, UpdateRoomRequest request) {
        log.info("[RoomService] Updating room ID: {}", roomId);

        Room room = getActiveRoomById(roomId);
        validateAndSetRoomName(room, request.getRoomName());

        roomMapper.updateEntityFromRequest(request, room);

        Room saved = roomRepository.save(room);

        log.info("[RoomService] Successfully updated room ID: {} for hotel ID: {}", saved.getId(), saved.getHotelId());

        clearRoomCaches(saved.getId(), saved.getHotelId());
        HotelSummaryResponse hotel = fetchHotelSummaryQuietly(saved.getHotelId());

        return roomMapper.toResponse(saved, hotel);
    }

    @Override
    @Transactional
    public void deleteRoom(Long roomId) {
        log.info("[RoomService] Deleting (soft-delete) room ID: {}", roomId);

        Room room = getActiveRoomById(roomId);
        room.setStatus(RoomStatus.DELETED);
        roomRepository.save(room);

        log.info("[RoomService] Successfully soft-deleted room ID: {}", roomId);
        clearRoomCaches(roomId, room.getHotelId());
    }

    // =========================================================================
    // PRIVATE HELPER METHODS
    // =========================================================================

    private Room getActiveRoomById(Long roomId) {
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> {
                    log.warn("[RoomService] Room not found with ID: {}", roomId);
                    return new ResourceNotFoundException("Room not found with id: " + roomId);
                });

        if (room.getStatus() == RoomStatus.DELETED) {
            log.warn("[RoomService] Room ID: {} is already DELETED", roomId);
            throw new ResourceNotFoundException("Room not found with id: " + roomId);
        }
        return room;
    }

    private HotelSummaryResponse fetchHotelSummaryOrThrow(Long hotelId) {
        try {
            log.debug("[RoomService] Fetching hotel summary via Feign for hotel ID: {}", hotelId);
            return hotelClient.getHotelById(hotelId);
        } catch (FeignException.NotFound ex) {
            log.warn("[RoomService] Hotel not found with ID: {}", hotelId);
            throw new ResourceNotFoundException("Hotel not found with id: " + hotelId);
        }
    }

    private HotelSummaryResponse fetchHotelSummaryQuietly(Long hotelId) {
        try {
            log.debug("[RoomService] Fetching hotel summary via Feign for hotel ID: {}", hotelId);
            return hotelClient.getHotelById(hotelId);
        } catch (Exception ex) { // Tangkap semua Feign/Connection exception
            log.warn("[RoomService] Hotel summary unavailable via Feign for hotel ID: {}. Reason: {}. Proceeding with null.",
                    hotelId, ex.getMessage());
            return null;
        }
    }

    private void validateAndSetRoomName(Room room, String newRoomName) {
        if (newRoomName == null || newRoomName.isBlank()) {
            return;
        }

        if (!room.getRoomName().equalsIgnoreCase(newRoomName)) {
            boolean isDuplicate = roomRepository.existsByHotelIdAndRoomNameIgnoreCaseAndStatusNot(
                    room.getHotelId(), newRoomName, RoomStatus.DELETED);

            if (isDuplicate) {
                log.warn("[RoomService] Update failed. Room number '{}' already exists for hotel ID: {}", newRoomName,
                        room.getHotelId());
                throw new BadRequestException("Room number already exists for this hotel");
            }
            room.setRoomName(newRoomName);
        }
    }

    private void clearRoomCaches(Long roomId, Long hotelId) {
        roomRedisService.deleteRoomById(roomId);
        roomRedisService.deleteRoomsByHotelId(hotelId);
        roomRedisService.deleteRefundPolicy(roomId);
        log.debug("[RoomService] Cleared Redis caches for room ID: {} and hotel ID: {}", roomId, hotelId);
    }

    @Override
    public org.springframework.data.domain.Page<RoomResponse> searchRooms(
            Long hotelId, String keyword, Integer minCapacity, java.math.BigDecimal maxPrice, org.springframework.data.domain.Pageable pageable) {
        log.info("[RoomService] Searching rooms. Hotel ID: {}, Keyword: {}, Min Capacity: {}, Max Price: {}",
                hotelId, keyword, minCapacity, maxPrice);

        org.springframework.data.jpa.domain.Specification<com.room_service.room.model.room.Room> spec = org.springframework.data.jpa.domain.Specification
                .where(RoomSpecification.hotelIdEquals(hotelId))
                .and(RoomSpecification.nameContains(keyword))
                .and(RoomSpecification.maxOccupancyGreaterThanOrEqual(minCapacity))
                .and(RoomSpecification.basePriceLessThanOrEqual(maxPrice))
                .and(RoomSpecification.statusEquals(RoomStatus.ACTIVE));

        org.springframework.data.domain.Page<com.room_service.room.model.room.Room> roomsPage = roomRepository.findAll(spec, pageable);

        return roomsPage.map(room -> {
            com.room_service.room.client.HotelSummaryResponse hotel = fetchHotelSummaryQuietly(room.getHotelId());
            return roomMapper.toResponse(room, hotel);
        });
    }
}