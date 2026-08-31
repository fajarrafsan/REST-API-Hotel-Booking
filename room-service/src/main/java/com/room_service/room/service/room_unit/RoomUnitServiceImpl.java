package com.room_service.room.service.room_unit;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.room_service.exception.BadRequestException;
import com.room_service.exception.ResourceNotFoundException;
import com.room_service.redis.RoomRedisService;
import com.room_service.room.dto.room_unit.BulkCreateRoomUnitRequest;
import com.room_service.room.dto.room_unit.CreateRoomUnitRequest;
import com.room_service.room.dto.room_unit.RoomInventorySummaryResponse;
import com.room_service.room.dto.room_unit.RoomUnitResponse;
import com.room_service.room.dto.room_unit.UpdateRoomUnitRequest;
import com.room_service.room.mapper.RoomUnitMapper;
import com.room_service.room.model.room.Room;
import com.room_service.room.model.room.RoomStatus;
import com.room_service.room.model.roomUnit.RoomUnit;
import com.room_service.room.model.roomUnit.RoomUnitStatus;
import com.room_service.room.repository.RoomRepository;
import com.room_service.room.repository.RoomUnitRepository;
import com.room_service.room.service.room_availability.RoomAvailabilityService;
import com.room_service.room.client.HousekeepingClient;
import com.room_service.room.client.dto.CreateHousekeepingTaskRequest;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RoomUnitServiceImpl implements RoomUnitService {

    private final RoomRepository roomRepository;
    private final RoomUnitRepository roomUnitRepository;
    private final RoomUnitMapper roomUnitMapper;
    private final RoomAvailabilityService roomAvailabilityService;
    private final RoomRedisService roomRedisService;
    private final HousekeepingClient housekeepingClient;
    private final com.room_service.event.RoomEventPublisher roomEventPublisher;

    @Override
    @Transactional
    public RoomUnitResponse createUnit(Long roomId, CreateRoomUnitRequest request) {
        String roomNumber = request.getRoomNumber();
        log.info("[RoomUnitService] Starting creation of room unit '{}' for room ID: {}", roomNumber, roomId);

        Room room = getValidRoom(roomId);
        validateRoomNumberUniqueness(roomId, roomNumber);

        RoomUnit savedUnit = roomUnitRepository.save(roomUnitMapper.toEntity(room, request));

        roomAvailabilityService.recalculateAvailabilityByRoomId(roomId);
        evictRoomUnitCache(roomId);

        log.info("[RoomUnitService] Successfully created unit ID: {} and updated availability", savedUnit.getId());
        return roomUnitMapper.toResponse(savedUnit, room.getId(), room.getRoomName());
    }

    @Override
    @Transactional
    public List<RoomUnitResponse> bulkCreateUnits(Long roomId, BulkCreateRoomUnitRequest request) {
        List<CreateRoomUnitRequest> items = request != null ? request.getItems() : null;
        int totalRequested = items != null ? items.size() : 0;

        log.info("[RoomUnitService] Starting bulk creation of {} units for room ID: {}", totalRequested, roomId);

        Room room = getValidRoom(roomId);

        if (totalRequested == 0) {
            log.warn("[RoomUnitService] Bulk create failed: Empty request items");
            throw new BadRequestException("Room units are required");
        }

        validateRoomNumbersForBulkCreate(roomId, items);

        List<RoomUnit> units = items.stream()
                .map(item -> roomUnitMapper.toEntity(room, item))
                .toList();

        try {
            List<RoomUnit> savedUnits = roomUnitRepository.saveAll(units);
            roomAvailabilityService.recalculateAvailabilityByRoomId(roomId);

            log.info("[RoomUnitService] Successfully bulk-created {} units for room ID: {}", savedUnits.size(), roomId);
            evictRoomUnitCache(roomId);
            return savedUnits.stream()
                    .map(u -> roomUnitMapper.toResponse(u, room.getId(), room.getRoomName()))
                    .toList();

        } catch (DataIntegrityViolationException e) {
            log.error("[RoomUnitService] DataIntegrityViolationException during bulk insert for room ID: {}", roomId,
                    e);
            throw new BadRequestException("One or more room numbers already exist. Please check and try again.");
        }
    }

    @Override
    public List<RoomUnitResponse> getUnitsByRoomId(Long roomId) {
        log.info("[RoomUnitService] Fetching all active units for room ID: {}", roomId);
        Room room = getValidRoom(roomId);

        return roomRedisService.getRoomUnits(roomId)
                .orElseGet(() -> {
                    log.debug("[RoomUnitService] Cache MISS for room units, room ID: {}", roomId);

                    List<RoomUnit> units = roomUnitRepository.findByRoom_IdAndStatusNotOrderByRoomNumberAsc(
                            roomId, RoomUnitStatus.DELETED);

                    List<RoomUnitResponse> responses = units.stream()
                            .map(u -> roomUnitMapper.toResponse(u, room.getId(), room.getRoomName()))
                            .toList();

                    roomRedisService.cacheRoomUnits(roomId, responses);

                    log.info("[RoomUnitService] Successfully retrieved {} units for room ID: {}", responses.size(),
                            roomId);
                    return responses;
                });
    }

    @Override
    public RoomUnitResponse getUnitById(Long unitId) {
        RoomUnit unit = getValidRoomUnit(unitId);
        return roomUnitMapper.toResponse(unit, unit.getRoom().getId(), unit.getRoom().getRoomName());
    }

    @Override
    public Long getHotelIdByUnitId(Long unitId) {
        return getValidRoomUnit(unitId).getRoom().getHotelId();
    }

    @Override
    @Transactional(readOnly = true)
    public RoomInventorySummaryResponse getInventorySummary() {
        log.info("[RoomUnitService] Building system-wide room-unit inventory summary");

        long totalUnits = roomUnitRepository.countByStatusNot(RoomUnitStatus.DELETED);
        long availableUnits = roomUnitRepository.countByStatusIn(List.of(RoomUnitStatus.AVAILABLE));
        long occupiedUnits = roomUnitRepository.countByStatusIn(List.of(RoomUnitStatus.OCCUPIED));
        long reservedUnits = roomUnitRepository.countByStatusIn(List.of(RoomUnitStatus.RESERVED));
        long outOfServiceUnits = roomUnitRepository.countByStatusIn(
                List.of(RoomUnitStatus.MAINTENANCE, RoomUnitStatus.OUT_OF_ORDER));
        long housekeepingUnits = roomUnitRepository.countByStatusIn(
                List.of(RoomUnitStatus.DIRTY, RoomUnitStatus.CLEANING));
        long roomTypesWithUnits = roomUnitRepository.countDistinctRoomsWithUnits(RoomUnitStatus.DELETED);

        log.info("[RoomUnitService] Inventory summary: total={}, available={}, occupied={}, outOfService={}",
                totalUnits, availableUnits, occupiedUnits, outOfServiceUnits);

        return RoomInventorySummaryResponse.builder()
                .totalUnits(totalUnits)
                .availableUnits(availableUnits)
                .occupiedUnits(occupiedUnits)
                .reservedUnits(reservedUnits)
                .outOfServiceUnits(outOfServiceUnits)
                .housekeepingUnits(housekeepingUnits)
                .roomTypesWithUnits(roomTypesWithUnits)
                .build();
    }

    @Override
    @Transactional
    public RoomUnitResponse updateUnit(Long unitId, UpdateRoomUnitRequest request) {
        log.info("[RoomUnitService] Starting update for room unit ID: {}", unitId);

        RoomUnit unit = getValidRoomUnit(unitId);
        Long roomId = unit.getRoom().getId();

        updateRoomNumberIfChanged(unit, request.getRoomNumber());
        applyOptionalFields(unit, request);

        roomUnitRepository.saveAndFlush(unit);

        roomAvailabilityService.recalculateAvailabilityByRoomId(roomId);
        evictRoomUnitCache(roomId);

        log.info("[RoomUnitService] Successfully completed update for room unit ID: {}", unitId);
        return roomUnitMapper.toResponse(unit, roomId, unit.getRoom().getRoomName());
    }

    @Override
    @Transactional
    public void deleteUnit(Long unitId) {
        log.info("[RoomUnitService] Starting soft-delete for room unit ID: {}", unitId);

        RoomUnit unit = getValidRoomUnit(unitId);
        unit.setStatus(RoomUnitStatus.DELETED);

        roomUnitRepository.saveAndFlush(unit);

        roomAvailabilityService.recalculateAvailabilityByRoomId(unit.getRoom().getId());
        evictRoomUnitCache(unit.getRoom().getId());

        log.info("[RoomUnitService] Successfully soft-deleted room unit ID: {}", unitId);
    }

    @Override
    @Transactional
    public void markAllUnitsOutOfOrder(Long roomId) {
        log.info("[RoomUnitService] Starting mass OUT_OF_ORDER update for room ID: {}", roomId);

        getValidRoom(roomId);

        roomUnitRepository.updateStatusByRoomId(roomId, RoomUnitStatus.OUT_OF_ORDER, RoomUnitStatus.DELETED);

        roomAvailabilityService.recalculateAvailabilityByRoomId(roomId);
        evictRoomUnitCache(roomId);

        log.info("[RoomUnitService] Successfully marked units OUT_OF_ORDER for room ID: {}", roomId);
    }

    @Override
    @Transactional
    public void markAsOccupied(Long roomUnitId) {
        log.info("[RoomUnitService] Starting to mark room unit ID: {} as OCCUPIED", roomUnitId);

        RoomUnit unit = getValidRoomUnitForUpdate(roomUnitId);
        Long roomId = unit.getRoom().getId();

        if (unit.getStatus() != RoomUnitStatus.AVAILABLE) {
            throw new BadRequestException(
                    "Room unit is not available for check-in (current status: " + unit.getStatus() + ")");
        }

        unit.setStatus(RoomUnitStatus.OCCUPIED);

        // --- PERBAIKAN: Ubah save menjadi saveAndFlush ---
        roomUnitRepository.saveAndFlush(unit);

        roomAvailabilityService.recalculateAvailabilityByRoomId(roomId);
        evictRoomUnitCache(roomId);

        log.info("[RoomUnitService] Successfully marked room unit ID: {} as OCCUPIED", roomUnitId);
    }

    @Override
    @Transactional
    public void checkoutRoomUnit(Long roomUnitId, Long bookingId) {
        log.info("[RoomUnitService] Starting checkout for room unit ID: {}, booking ID: {}", roomUnitId, bookingId);

        RoomUnit unit = getValidRoomUnitForUpdate(roomUnitId);
        Long roomId = unit.getRoom().getId();
        Long hotelId = unit.getRoom().getHotelId();

        if (unit.getStatus() != RoomUnitStatus.OCCUPIED) {
            throw new BadRequestException(
                    "Only an occupied room unit can be checked out (current status: " + unit.getStatus() + ")");
        }

        unit.setStatus(RoomUnitStatus.DIRTY);

        roomUnitRepository.saveAndFlush(unit);

        roomAvailabilityService.recalculateAvailabilityByRoomId(roomId);
        evictRoomUnitCache(roomId);

        log.info("[RoomUnitService] Successfully checked out room unit ID: {} (Status: DIRTY)", roomUnitId);

        try {
            CreateHousekeepingTaskRequest taskRequest = CreateHousekeepingTaskRequest.builder()
                    .roomUnitId(roomUnitId)
                    .bookingId(bookingId)
                    .hotelId(hotelId)
                    .taskType("CLEANING")
                    .notes("Auto-generated after checkout")
                    .build();
            housekeepingClient.createAutoTask(taskRequest);
            log.info("[RoomUnitService] Successfully triggered auto housekeeping task creation for room unit ID: {}", roomUnitId);
        } catch (Exception e) {
            log.error("[RoomUnitService] Failed to trigger housekeeping task creation for room unit ID: {}. Error: {}", roomUnitId, e.getMessage());
        }
    }

    @Override
    @Transactional
    public RoomUnitResponse updateRoomUnitStatus(Long unitId, RoomUnitStatus status) {
        log.info("[RoomUnitService] Request to update status for unit ID: {} to {}", unitId, status);
        RoomUnit unit = getValidRoomUnit(unitId);
        RoomUnitStatus previousStatus = unit.getStatus();
        unit.setStatus(status);
        RoomUnit saved = roomUnitRepository.save(unit);

        roomAvailabilityService.recalculateAvailabilityByRoomId(unit.getRoom().getId());
        evictRoomUnitCache(unit.getRoom().getId());

        if (status == RoomUnitStatus.AVAILABLE && previousStatus != RoomUnitStatus.AVAILABLE) {
            roomEventPublisher.publishRoomReady(saved);
        }

        return roomUnitMapper.toResponse(saved, unit.getRoom().getId(), unit.getRoom().getRoomName());
    }

    // ===================================================================================
    // PRIVATE HELPER METHODS (Murni Logika Bisnis & Database)
    // ===================================================================================

    private void evictRoomUnitCache(Long roomId) {
        roomRedisService.deleteRoomUnits(roomId);
        log.debug("[RoomUnitService] Cache invalidated for room units, room ID: {}", roomId);
    }

    private Room getValidRoom(Long roomId) {
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> {
                    log.warn("[RoomUnitService] Validation failed: Room not found with ID: {}", roomId);
                    return new ResourceNotFoundException("Room not found with id: " + roomId);
                });

        if (room.getStatus() == RoomStatus.DELETED) {
            log.warn("[RoomUnitService] Validation failed: Room ID {} is DELETED", roomId);
            throw new ResourceNotFoundException("Room not found with id: " + roomId);
        }
        return room;
    }

    private RoomUnit getValidRoomUnit(Long unitId) {
        RoomUnit unit = roomUnitRepository.findById(unitId)
                .orElseThrow(() -> {
                    log.warn("[RoomUnitService] Operation failed: Room unit not found with ID: {}", unitId);
                    return new ResourceNotFoundException("Room unit not found with id: " + unitId);
                });

        if (unit.getStatus() == RoomUnitStatus.DELETED) {
            log.warn("[RoomUnitService] Operation failed: Attempted to modify a DELETED room unit ID: {}", unitId);
            throw new ResourceNotFoundException("Room unit not found with id: " + unitId);
        }
        return unit;
    }

    private RoomUnit getValidRoomUnitForUpdate(Long unitId) {
        RoomUnit unit = roomUnitRepository.findByIdForUpdate(unitId)
                .orElseThrow(() -> {
                    log.warn("[RoomUnitService] Operation failed: Room unit not found with ID: {}", unitId);
                    return new ResourceNotFoundException("Room unit not found with id: " + unitId);
                });

        if (unit.getStatus() == RoomUnitStatus.DELETED) {
            log.warn("[RoomUnitService] Operation failed: Attempted to modify a DELETED room unit ID: {}", unitId);
            throw new ResourceNotFoundException("Room unit not found with id: " + unitId);
        }
        return unit;
    }

    private void updateRoomNumberIfChanged(RoomUnit unit, String newRoomNumber) {
        if (newRoomNumber != null && !newRoomNumber.isBlank()
                && !unit.getRoomNumber().equalsIgnoreCase(newRoomNumber)) {
            log.info("[RoomUnitService] Updating room number from '{}' to '{}'", unit.getRoomNumber(), newRoomNumber);

            // Kita bisa menggunakan kembali method validasi yang sudah ada! (Prinsip DRY)
            validateRoomNumberUniqueness(unit.getRoom().getId(), newRoomNumber);
            unit.setRoomNumber(newRoomNumber);
        }
    }

    private void applyOptionalFields(RoomUnit unit, UpdateRoomUnitRequest request) {
        if (request.getFloor() != null)
            unit.setFloor(request.getFloor());
        if (request.getNotes() != null)
            unit.setNotes(request.getNotes());
        if (request.getStatus() != null) {
            log.info("[RoomUnitService] Status changed to: {}", request.getStatus());
            unit.setStatus(request.getStatus());
        }
    }

    private void validateRoomNumberUniqueness(Long roomId, String roomNumber) {
        if (roomUnitRepository.existsByRoom_IdAndRoomNumberIgnoreCaseAndStatusNot(
                roomId, roomNumber, RoomUnitStatus.DELETED)) {

            log.warn("[RoomUnitService] Create/Update failed: Room number '{}' already exists for room ID: {}",
                    roomNumber, roomId);
            throw new BadRequestException("Room number already exists for this room type");
        }
    }

    private void validateRoomNumbersForBulkCreate(Long roomId, List<CreateRoomUnitRequest> items) {
        log.info("[RoomUnitService] Validating {} room numbers for duplicates (Internal & DB)...", items.size());

        Set<String> seenInRequest = new HashSet<>();
        Set<String> existingNumbersInDb = roomUnitRepository
                .findRoomNumbersByRoom_IdAndStatusNot(roomId, RoomUnitStatus.DELETED)
                .stream()
                .map(String::toLowerCase)
                .collect(Collectors.toSet());

        for (CreateRoomUnitRequest item : items) {
            String normalizedNumber = item.getRoomNumber().trim().toLowerCase();

            if (!seenInRequest.add(normalizedNumber)) {
                log.warn("[RoomUnitService] Bulk create failed: Internal duplicate found '{}'", item.getRoomNumber());
                throw new BadRequestException("Duplicate room number in request: " + item.getRoomNumber());
            }

            if (existingNumbersInDb.contains(normalizedNumber)) {
                log.warn("[RoomUnitService] Bulk create failed: Room number '{}' already exists in DB",
                        item.getRoomNumber());
                throw new BadRequestException("Room number already exists: " + item.getRoomNumber());
            }
        }
    }
}
