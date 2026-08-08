package com.room_service.room.service.room_availability;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.room_service.exception.BadRequestException;
import com.room_service.exception.ResourceNotFoundException;
import com.room_service.redis.RoomAvailabilityRedisService;
import com.room_service.room.dto.availability.BulkUpsertRoomAvailabilityRequest;
import com.room_service.room.dto.availability.ReleaseRoomAvailabilityRequest;
import com.room_service.room.dto.availability.ReserveRoomAvailabilityRequest;
import com.room_service.room.dto.availability.RoomAvailabilityResponse;
import com.room_service.room.dto.availability.RoomAvailabilityUpsertRequest;
import com.room_service.room.dto.availability.UpdateRoomAvailabilityRequest;
import com.room_service.room.mapper.RoomAvailabilityMapper;
import com.room_service.room.model.room.Room;
import com.room_service.room.model.room.RoomStatus;
import com.room_service.room.model.roomUnit.RoomUnitStatus;
import com.room_service.room.model.room_availability.RoomAvailability;
import com.room_service.room.model.room_availability.RoomAvailabilityStatus;
import com.room_service.room.repository.RoomAvailabilityRepository;
import com.room_service.room.repository.RoomRepository;
import com.room_service.room.repository.RoomUnitRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RoomAvailabilityServiceImpl implements RoomAvailabilityService {

        private final RoomRepository roomRepository;
        private final RoomUnitRepository roomUnitRepository;
        private final RoomAvailabilityRepository roomAvailabilityRepository;
        private final RoomAvailabilityMapper roomAvailabilityMapper;
        private final RoomAvailabilityRedisService roomAvailabilityRedisService;

        private static final int LIMITED_THRESHOLD = 2;

        @Override
        @Transactional
        public RoomAvailabilityResponse upsertAvailability(Long roomId, RoomAvailabilityUpsertRequest request) {
                log.info("[RoomAvailabilityService] Starting single-date upsert for room ID: {} on date: {}",
                                roomId, request.getAvailabilityDate());

                Room room = getValidRoom(roomId);

		int totalInventory = getTotalInventory(roomId);
		int reservedInventory = request.getReservedInventory();
		int outOfOrderCount = getPhysicallyUnavailableUnitCount(roomId);
		int dirtyCleaningCount = getDirtyOrCleaningUnitCount(roomId);
		int maintenanceInventory = Math.max(request.getMaintenanceInventory(), outOfOrderCount);

                log.info("[RoomAvailabilityService] Validating inventory limits. Total: {}, Reserved: {}, Maintenance: {}",
                                totalInventory, reservedInventory, maintenanceInventory);
                validateInventory(totalInventory, reservedInventory, maintenanceInventory);

                int availableInventory = computeAvailableInventory(
                                totalInventory, reservedInventory, maintenanceInventory,
                                request.getAvailabilityDate(), dirtyCleaningCount);
                availableInventory = Math.max(0, availableInventory);
                log.info("[RoomAvailabilityService] Calculated available inventory: {} for date: {} (todayOpsBlock applied only if date is today)",
                                availableInventory, request.getAvailabilityDate());

                RoomAvailabilityStatus calculatedStatus = resolveStatus(
                                totalInventory, availableInventory, reservedInventory, maintenanceInventory,
                                request.getStatus());

                RoomAvailability availability = getOrCreateAvailability(room, request.getAvailabilityDate());

                applyFields(availability, totalInventory, availableInventory, reservedInventory,
                                maintenanceInventory, calculatedStatus, request.getNotes());

                RoomAvailability saved = roomAvailabilityRepository.saveAndFlush(availability);

                log.info(
                                "[RoomAvailabilityService] Successfully completed upsert. Saved availability ID: {} for room ID: {} on date: {}",
                                saved.getId(), roomId, request.getAvailabilityDate());

                evictAvailabilityCache(roomId);

                return roomAvailabilityMapper.toResponse(saved, room.getId(), room.getRoomName());
        }

        @Override
        @Transactional
        public List<RoomAvailabilityResponse> bulkUpsertAvailability(Long roomId,
                        BulkUpsertRoomAvailabilityRequest request) {
                int totalRequested = request != null && request.getItems() != null ? request.getItems().size() : 0;
                log.info("[RoomAvailabilityService] Starting bulk upsert of {} availability items for room ID: {}",
                                totalRequested, roomId);

                Room room = getValidRoom(roomId);
                validateBulkUpsertPayload(roomId, request, totalRequested);

                int totalInventory = getTotalInventory(roomId);
                log.info("[RoomAvailabilityService] Total inventory for room ID: {} is {}", roomId, totalInventory);

                Map<LocalDate, RoomAvailability> existingMap = fetchExistingAvailabilitiesAsMap(roomId,
                                request.getItems());
                log.info("[RoomAvailabilityService] Found {} existing records in DB out of {} requested dates",
                                existingMap.size(), totalRequested);

		List<RoomAvailability> toSave = new ArrayList<>();

		int outOfOrderCount = getPhysicallyUnavailableUnitCount(roomId);
		int dirtyCleaningCount = getDirtyOrCleaningUnitCount(roomId);
		log.info(
                                "[RoomAvailabilityService] Current OUT_OF_ORDER/MAINTENANCE unit count for room ID: {} is {}. DIRTY/CLEANING: {} (today-only).",
                                roomId, outOfOrderCount, dirtyCleaningCount);

		for (RoomAvailabilityUpsertRequest item : request.getItems()) {
			int clampedMaintenance = Math.max(item.getMaintenanceInventory(), outOfOrderCount);

			if (item.getMaintenanceInventory() < outOfOrderCount) {
				log.info(
						"[RoomAvailabilityService] Date {}: Requested maintenance ({}) is lower than actual OUT_OF_ORDER count ({}). Clamping applied.",
						item.getAvailabilityDate(), item.getMaintenanceInventory(),
						outOfOrderCount);
			}

			validateInventory(totalInventory, item.getReservedInventory(), clampedMaintenance);
                        int availableInventory = Math.max(0, computeAvailableInventory(
                                        totalInventory, item.getReservedInventory(), clampedMaintenance,
                                        item.getAvailabilityDate(), dirtyCleaningCount));

                        RoomAvailabilityStatus calculatedStatus = resolveStatus(
                                        totalInventory, availableInventory, item.getReservedInventory(),
                                        clampedMaintenance, item.getStatus());

                        log.debug(
                                        "[RoomAvailabilityService] Date {}: Calculated available inventory: {} (Total: {} - Reserved: {} - Maintenance: {})",
                                        item.getAvailabilityDate(), availableInventory, totalInventory,
                                        item.getReservedInventory(),
                                        clampedMaintenance);

                        RoomAvailability availability = existingMap.getOrDefault(
                                        item.getAvailabilityDate(),
                                        RoomAvailability.builder().room(room)
                                                        .availabilityDate(item.getAvailabilityDate()).build());

                        applyFields(availability, totalInventory, availableInventory, item.getReservedInventory(),
                                        clampedMaintenance, calculatedStatus, item.getNotes());

                        toSave.add(availability);
                }

                return saveBulkAvailabilities(roomId, toSave, room);
        }

        @Override
        public List<RoomAvailabilityResponse> getByRoomIdAndDateRange(Long roomId, LocalDate from, LocalDate to) {
                log.info("[RoomAvailabilityService] Fetching availability for room ID: {} from {} to {}", roomId, from,
                                to);

                Room room = getValidRoom(roomId);
                validateDateRange(roomId, from, to);

                return roomAvailabilityRedisService.getRoomAvailability(roomId, from, to)
                                .orElseGet(() -> {
                                        log.debug("[RoomAvailabilityService] Cache MISS for availability, room ID: {} from {} to {}",
                                                        roomId, from, to);

                                        List<RoomAvailability> availabilities = roomAvailabilityRepository
                                                        .findByRoom_IdAndAvailabilityDateBetweenOrderByAvailabilityDateAsc(
                                                                        roomId, from, to);

                                        List<RoomAvailabilityResponse> responses = availabilities.stream()
                                                        .map(a -> roomAvailabilityMapper.toResponse(a,
                                                                        room.getId(), room.getRoomName()))
                                                        .toList();

                                        roomAvailabilityRedisService.cacheRoomAvailability(roomId, from, to, responses);

                                        log.info("[RoomAvailabilityService] Successfully retrieved {} availability records for room ID: {}",
                                                        responses.size(), roomId);

                                        return responses;
                                });
        }

        @Override
        @Transactional
        public RoomAvailabilityResponse updateAvailability(Long availabilityId, UpdateRoomAvailabilityRequest request) {
                log.info("[RoomAvailabilityService] Starting update for availability ID: {}", availabilityId);

		RoomAvailability availability = getValidAvailability(availabilityId);
		Long roomId = availability.getRoom().getId();
		int totalInventory = getTotalInventory(roomId);
		int outOfOrderCount = getPhysicallyUnavailableUnitCount(roomId);
		int dirtyCleaningCount = getDirtyOrCleaningUnitCount(roomId);

                int reservedInventory = request.getReservedInventory() != null ? request.getReservedInventory()
                                : availability.getReservedInventory();
                int maintenanceInventory = Math.max(
                                request.getMaintenanceInventory() != null ? request.getMaintenanceInventory()
                                                : availability.getMaintenanceInventory(),
                                outOfOrderCount);

                log.info(
                                "[RoomAvailabilityService] Validating partial update inventory. Total: {}, Reserved: {}, Maintenance: {}",
                                totalInventory, reservedInventory, maintenanceInventory);
                validateInventory(totalInventory, reservedInventory, maintenanceInventory);

                updateDateIfChanged(availability, request.getAvailabilityDate());

                LocalDate effectiveDate = availability.getAvailabilityDate();
                int availableInventory = computeAvailableInventory(
                                totalInventory, reservedInventory, maintenanceInventory,
                                effectiveDate, dirtyCleaningCount);
                availableInventory = Math.max(0, availableInventory);
                log.info("[RoomAvailabilityService] Calculated new available inventory: {} for availability ID: {}",
                                availableInventory, availabilityId);

                RoomAvailabilityStatus calculatedStatus = resolveStatus(
                                totalInventory, availableInventory, reservedInventory, maintenanceInventory,
                                request.getStatus());

                String notes = request.getNotes() != null ? request.getNotes() : availability.getNotes();

                applyFields(availability, totalInventory, availableInventory, reservedInventory,
                                maintenanceInventory, calculatedStatus, notes);

                RoomAvailability saved = roomAvailabilityRepository.saveAndFlush(availability); // 🌟 PERBAIKAN
                log.info("[RoomAvailabilityService] Successfully updated availability ID: {}", availabilityId);

                evictAvailabilityCache(roomId);

                return roomAvailabilityMapper.toResponse(saved, roomId, availability.getRoom().getRoomName());
        }

	@Override
	@Transactional
	public void deleteAvailability(Long availabilityId) {
		log.info("[RoomAvailabilityService] Starting deletion for availability ID: {}", availabilityId);

		RoomAvailability availability = getValidAvailability(availabilityId);
		Long roomId = availability.getRoom().getId();

		if (availability.getReservedInventory() > 0) {
			log.warn("[RoomAvailabilityService] Cannot delete availability ID {} with {} active reservations",
					availabilityId, availability.getReservedInventory());
			throw new BadRequestException(
					"Cannot delete availability with active reservations. Please cancel all bookings first.");
		}

		roomAvailabilityRepository.delete(availability);

		evictAvailabilityCache(roomId);

		log.info("[RoomAvailabilityService] Successfully deleted availability ID: {}", availabilityId);
	}

        @Override
        @Transactional
        public void recalculateAvailabilityByRoomId(Long roomId) {
                log.info("[RoomAvailabilityService] Starting availability recalculation for room ID: {}", roomId);

		getValidRoom(roomId);

		int totalInventory = getTotalInventory(roomId);
		int outOfOrderCount = getPhysicallyUnavailableUnitCount(roomId);
		int dirtyCleaningCount = getDirtyOrCleaningUnitCount(roomId);

		log.info("[RoomAvailabilityService] Current total inventory: {}, OOO/MAINTENANCE: {}, DIRTY/CLEANING: {} for room ID: {}",
                                totalInventory, outOfOrderCount, dirtyCleaningCount, roomId);

                LocalDate today = LocalDate.now();

                List<RoomAvailability> availabilities = roomAvailabilityRepository
                                .findByRoom_IdAndAvailabilityDateGreaterThanEqualOrderByAvailabilityDateAsc(roomId,
                                                today);

                log.info("[RoomAvailabilityService] Found {} upcoming calendar dates (from {}) to recalculate for room ID: {}",
                                availabilities.size(), today, roomId);

                if (availabilities.isEmpty()) {
                        log.info("[RoomAvailabilityService] No future availability records found for room ID: {}. Skipping calculation.",
                                        roomId);
                        return;
                }

                for (RoomAvailability availability : availabilities) {
                        recalculateSingleAvailability(availability, totalInventory, outOfOrderCount, dirtyCleaningCount);
                }

                roomAvailabilityRepository.saveAllAndFlush(availabilities);

                log.info("[RoomAvailabilityService] Successfully recalculated and saved availability for room ID: {}",
                                roomId);

                evictAvailabilityCache(roomId);
        }

        @Override
        @Transactional
        public void reserveAvailability(Long roomId, ReserveRoomAvailabilityRequest request) {
                log.info("[RoomAvailabilityService] Reserving {} room(s) for roomId: {} from {} to {} (Booking: {})",
                                request.getQuantity(), roomId, request.getCheckInDate(), request.getCheckOutDate(),
                                request.getBookingCode());

                getValidRoom(roomId);
                List<LocalDate> stayDates = request.getCheckInDate().datesUntil(request.getCheckOutDate()).toList();

                List<RoomAvailability> availabilities = roomAvailabilityRepository
                                .findAndLockByRoomIdAndDates(roomId, stayDates);

                if (availabilities.size() != stayDates.size()) {
                        throw new BadRequestException("Availability records not found for all requested dates");
		}

		int totalInventory = getTotalInventory(roomId);
		int outOfOrderCount = getPhysicallyUnavailableUnitCount(roomId);
		int dirtyCleaningCount = getDirtyOrCleaningUnitCount(roomId);

		for (RoomAvailability availability : availabilities) {
                        if (availability.getStatus() == RoomAvailabilityStatus.CLOSED) {
                                throw new BadRequestException(
                                                "Room is closed on date: " + availability.getAvailabilityDate());
                        }

                        int newReserved = availability.getReservedInventory() + request.getQuantity();
                        int newMaintenance = Math.max(availability.getMaintenanceInventory(), outOfOrderCount);

                        validateInventory(totalInventory, newReserved, newMaintenance);

                        int newAvailable = computeAvailableInventory(
                                        totalInventory, newReserved, newMaintenance,
                                        availability.getAvailabilityDate(), dirtyCleaningCount);
                        if (newAvailable < 0) {
                                throw new BadRequestException(
                                                "Not enough sellable inventory for date: "
                                                                + availability.getAvailabilityDate());
                        }
                        availability.setTotalInventory(totalInventory);
                        availability.setReservedInventory(newReserved);
                        availability.setMaintenanceInventory(newMaintenance);
                        availability.setAvailableInventory(newAvailable);
                        availability.setStatus(resolveStatus(totalInventory, newAvailable, newReserved, newMaintenance,
                                        availability.getStatus()));
                }

                roomAvailabilityRepository.saveAllAndFlush(availabilities);
                evictAvailabilityCache(roomId);
                log.info("[RoomAvailabilityService] Successfully reserved availability for roomId: {}", roomId);
        }

	@Override
	@Transactional
	public void releaseAvailability(Long roomId, ReleaseRoomAvailabilityRequest request) {
		log.info("[RoomAvailabilityService] Releasing {} room(s) for roomId: {} from {} to {} (Booking: {})",
				request.getQuantity(), roomId, request.getCheckInDate(), request.getCheckOutDate(),
				request.getBookingCode());

		getValidRoom(roomId);
		List<LocalDate> stayDates = request.getCheckInDate().datesUntil(request.getCheckOutDate()).toList();

		List<RoomAvailability> availabilities = roomAvailabilityRepository
				.findAndLockByRoomIdAndDates(roomId, stayDates);

		int totalInventory = getTotalInventory(roomId);
		int outOfOrderCount = getPhysicallyUnavailableUnitCount(roomId);
		int dirtyCleaningCount = getDirtyOrCleaningUnitCount(roomId);

		for (RoomAvailability availability : availabilities) {
                        int newReserved = Math.max(0, availability.getReservedInventory() - request.getQuantity());
                        int newMaintenance = Math.max(availability.getMaintenanceInventory(), outOfOrderCount);

                        validateInventory(totalInventory, newReserved, newMaintenance);

                        int newAvailable = computeAvailableInventory(
                                        totalInventory, newReserved, newMaintenance,
                                        availability.getAvailabilityDate(), dirtyCleaningCount);
                        availability.setTotalInventory(totalInventory);
                        availability.setReservedInventory(newReserved);
                        availability.setMaintenanceInventory(newMaintenance);
                        availability.setAvailableInventory(Math.max(0, newAvailable));
                        availability.setStatus(resolveStatus(totalInventory, Math.max(0, newAvailable), newReserved,
                                        newMaintenance, availability.getStatus()));
                }

                // 🌟 PERBAIKAN: Ubah jadi saveAllAndFlush
                roomAvailabilityRepository.saveAllAndFlush(availabilities);
                evictAvailabilityCache(roomId);
                log.info("[RoomAvailabilityService] Successfully released availability for roomId: {}", roomId);
        }

        // ===================================================================================
        // PRIVATE HELPER METHODS (Murni Logika Bisnis & Database)
        // ===================================================================================

        private Room getValidRoom(Long roomId) {
                if (roomId == null) {
                        log.warn("[RoomAvailabilityService] Validation failed: Room ID is null");
                        throw new BadRequestException("Room id must not be null");
                }

                Room room = roomRepository.findById(roomId)
                                .orElseThrow(() -> {
                                        log.warn("[RoomAvailabilityService] Validation failed: Room not found with ID: {}",
                                                        roomId);
                                        return new ResourceNotFoundException("Room not found with id: " + roomId);
                                });

                if (room.getStatus() == RoomStatus.DELETED) {
                        log.warn("[RoomAvailabilityService] Validation failed: Room ID {} status is DELETED", roomId);
                        throw new ResourceNotFoundException("Room not found with id: " + roomId);
                }
                return room;
        }

        private RoomAvailability getValidAvailability(Long availabilityId) {
                return roomAvailabilityRepository.findById(availabilityId)
                                .orElseThrow(() -> {
                                        log.warn("[RoomAvailabilityService] Delete/Update failed: Availability not found with ID: {}",
                                                        availabilityId);
                                        return new ResourceNotFoundException(
                                                        "Room availability not found with id: " + availabilityId);
                                });
        }

        private int getTotalInventory(Long roomId) {
                return (int) roomUnitRepository.countByRoom_IdAndStatusNot(roomId, RoomUnitStatus.DELETED);
        }

	private int getPhysicallyUnavailableUnitCount(Long roomId) {
		return (int) roomUnitRepository.countByRoom_IdAndStatusIn(
				roomId, List.of(
						RoomUnitStatus.OUT_OF_ORDER,
						RoomUnitStatus.MAINTENANCE));
	}

        /**
         * Housekeeping in progress — reduces sellable stock for {@code LocalDate.now()} only.
         * Never persisted into {@code maintenanceInventory}.
         */
        private int getDirtyOrCleaningUnitCount(Long roomId) {
                return (int) roomUnitRepository.countByRoom_IdAndStatusIn(
                                roomId, List.of(
                                                RoomUnitStatus.DIRTY,
                                                RoomUnitStatus.CLEANING));
        }

        /**
         * {@code available = total - reserved - maintenance - (today ? dirty/cleaning : 0)}
         */
        private int computeAvailableInventory(int totalInventory, int reservedInventory, int maintenanceInventory,
                        LocalDate availabilityDate, int dirtyCleaningCount) {
                int todayOpsBlock = (availabilityDate != null && availabilityDate.equals(LocalDate.now()))
                                ? Math.max(0, dirtyCleaningCount)
                                : 0;
                return totalInventory - reservedInventory - maintenanceInventory - todayOpsBlock;
        }

        private void validateInventory(int totalInventory, int reserved, int maintenance) {
                if (totalInventory < 0 || reserved < 0 || maintenance < 0) {
                        log.warn(
                                        "[RoomAvailabilityService] Validation failed: Negative inventory values. Total: {}, Reserved: {}, Maintenance: {}",
                                        totalInventory, reserved, maintenance);
                        throw new BadRequestException("Inventory values cannot be negative");
                }

                if (totalInventory - reserved - maintenance < 0) {
                        log.warn(
                                        "[RoomAvailabilityService] Validation failed: Overbooking detected! Reserved ({}) + Maintenance ({}) exceeds Total Inventory ({})",
                                        reserved, maintenance, totalInventory);
                        throw new BadRequestException(
                                        "reservedInventory + maintenanceInventory cannot exceed totalInventory");
                }
        }

        private void validateBulkUpsertPayload(Long roomId, BulkUpsertRoomAvailabilityRequest request,
                        int totalRequested) {
                if (totalRequested == 0) {
                        log.warn("[RoomAvailabilityService] Bulk upsert failed: Empty request items for room ID: {}",
                                        roomId);
                        throw new BadRequestException("Availability items are required");
                }

                Set<LocalDate> uniqueDates = new HashSet<>();
                for (RoomAvailabilityUpsertRequest item : request.getItems()) {
                        if (!uniqueDates.add(item.getAvailabilityDate())) {
                                log.warn("[RoomAvailabilityService] Bulk upsert failed: Duplicate date {} found in request payload",
                                                item.getAvailabilityDate());
                                throw new BadRequestException("Duplicate availability date in request: "
                                                + item.getAvailabilityDate());
                        }
                }
        }

        private void validateDateRange(Long roomId, LocalDate from, LocalDate to) {
                if (from == null || to == null) {
                        log.warn("[RoomAvailabilityService] Fetch failed: 'from' or 'to' date is null for room ID: {}",
                                        roomId);
                        throw new BadRequestException("From and to dates are required");
                }
                if (from.isAfter(to)) {
                        log.warn("[RoomAvailabilityService] Fetch failed: 'from' date {} is after 'to' date {} for room ID: {}",
                                        from, to, roomId);
                        throw new BadRequestException("From date cannot be after to date");
                }
        }

        private Map<LocalDate, RoomAvailability> fetchExistingAvailabilitiesAsMap(Long roomId,
                        List<RoomAvailabilityUpsertRequest> items) {
                List<LocalDate> requestedDates = items.stream()
                                .map(RoomAvailabilityUpsertRequest::getAvailabilityDate)
                                .toList();

                return roomAvailabilityRepository
                                .findByRoom_IdAndAvailabilityDateInOrderByAvailabilityDateAsc(roomId, requestedDates)
                                .stream()
                                .collect(Collectors.toMap(RoomAvailability::getAvailabilityDate, a -> a));
        }

        private RoomAvailability getOrCreateAvailability(Room room, LocalDate date) {
                return roomAvailabilityRepository.findByRoom_IdAndAvailabilityDate(room.getId(), date)
                                .map(existing -> {
                                        log.info("[RoomAvailabilityService] Existing record found (ID: {}) for date: {}. Action: UPDATE",
                                                        existing.getId(), date);
                                        return existing;
                                })
                                .orElseGet(() -> {
                                        log.info("[RoomAvailabilityService] No record found for date: {}. Action: INSERT new record",
                                                        date);
                                        return RoomAvailability.builder()
                                                        .room(room)
                                                        .availabilityDate(date)
                                                        .build();
                                });
        }

        private void applyFields(RoomAvailability availability, int totalInventory, int availableInventory,
                        int reservedInventory,
                        int maintenanceInventory, RoomAvailabilityStatus finalStatus, String notes) {

                availability.setTotalInventory(totalInventory);
                availability.setAvailableInventory(availableInventory);
                availability.setReservedInventory(reservedInventory);
                availability.setMaintenanceInventory(maintenanceInventory);

                availability.setStatus(finalStatus);
                availability.setNotes(notes);
        }

        private void recalculateSingleAvailability(RoomAvailability availability, int totalInventory,
                        int outOfOrderCount, int dirtyCleaningCount) {
                int reserved = availability.getReservedInventory();
                int maintenance = Math.max(availability.getMaintenanceInventory(), outOfOrderCount);

                validateInventory(totalInventory, reserved, maintenance);

                int available = computeAvailableInventory(
                                totalInventory, reserved, maintenance,
                                availability.getAvailabilityDate(), dirtyCleaningCount);
                availability.setTotalInventory(totalInventory);
                // Persist maintenance baseline only (OOO/admin) — never bake DIRTY/CLEANING into the column.
                availability.setMaintenanceInventory(maintenance);
                availability.setAvailableInventory(Math.max(0, available));

                RoomAvailabilityStatus calculatedStatus = resolveStatus(
                                totalInventory, Math.max(0, available), reserved, maintenance, availability.getStatus());

                availability.setStatus(calculatedStatus);
        }

        private RoomAvailabilityStatus resolveStatus(int total, int available, int reserved, int maintenance,
                        RoomAvailabilityStatus requestedStatus) {

                if (requestedStatus == RoomAvailabilityStatus.CLOSED) {
                        return RoomAvailabilityStatus.CLOSED;
                }

                if (available <= 0) {
                        if (maintenance >= total) {
                                return RoomAvailabilityStatus.MAINTENANCE;
                        }
                        return RoomAvailabilityStatus.SOLD_OUT;
                }

                if (available <= LIMITED_THRESHOLD && total > LIMITED_THRESHOLD) {
                        return RoomAvailabilityStatus.LIMITED;
                }

                return RoomAvailabilityStatus.AVAILABLE;
        }

        private void updateDateIfChanged(RoomAvailability availability, LocalDate newDate) {
                if (newDate != null && !newDate.equals(availability.getAvailabilityDate())) {
                        log.info("[RoomAvailabilityService] Changing availability date from {} to {}",
                                        availability.getAvailabilityDate(), newDate);
                        availability.setAvailabilityDate(newDate);
                }
        }

        private List<RoomAvailabilityResponse> saveBulkAvailabilities(Long roomId, List<RoomAvailability> toSave,
                        Room room) {
                try {
                        log.info("[RoomAvailabilityService] Saving {} availability records to DB for room ID: {}",
                                        toSave.size(),
                                        roomId);

                        List<RoomAvailability> saved = roomAvailabilityRepository.saveAllAndFlush(toSave);

                        log.info("[RoomAvailabilityService] Successfully completed bulk upsert for room ID: {}",
                                        roomId);

                        evictAvailabilityCache(roomId);

                        return saved.stream()
                                        .map(a -> roomAvailabilityMapper.toResponse(a, room.getId(),
                                                        room.getRoomName()))
                                        .toList();
                } catch (DataIntegrityViolationException e) {
                        log.error("[RoomAvailabilityService] Data integrity violation during bulk upsert for room ID: {}",
                                        roomId,
                                        e);
                        throw new BadRequestException(
                                        "Availability data conflict. Some dates may already exist for this room.");
                }
        }

        private void evictAvailabilityCache(Long roomId) {

                if (TransactionSynchronizationManager.isSynchronizationActive()) {
                        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                                @Override
                                public void afterCommit() {
                                        roomAvailabilityRedisService.deleteRoomAvailability(roomId);
                                        log.debug("[RoomAvailabilityService] Cache evicted AFTER commit for room ID: {}",
                                                        roomId);
                                }
                        });
                } else {
                        roomAvailabilityRedisService.deleteRoomAvailability(roomId);
                }
        }

}