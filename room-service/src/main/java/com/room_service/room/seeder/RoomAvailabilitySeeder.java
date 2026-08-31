package com.room_service.room.seeder;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.room_service.room.model.room.Room;
import com.room_service.room.model.room_availability.RoomAvailability;
import com.room_service.room.model.room_availability.RoomAvailabilityStatus;
import com.room_service.room.model.roomUnit.RoomUnitStatus;
import com.room_service.room.repository.RoomAvailabilityRepository;
import com.room_service.room.repository.RoomRepository;
import com.room_service.room.repository.RoomUnitRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Seeder untuk tabel {@code room_availabilities}.
 *
 * <p>Berjalan setelah {@link RoomUnitSeeder} (@Order 4). Untuk setiap kamar,
 * menghasilkan catatan ketersediaan bergulir untuk satu tahun ke depan.
 * Unit MAINTENANCE/OUT_OF_ORDER tidak dihitung sebagai kamar tersedia.</p>
 *
 * <p>Seeder hanya menambah tanggal yang belum ada. Baris yang sudah dipakai
 * reservasi tidak pernah ditimpa, sehingga aman dijalankan setiap startup.</p>
 */
@Component
@ConditionalOnProperty(name = "app.seeder.enabled", havingValue = "true")
@Order(4)
@RequiredArgsConstructor
@Slf4j
public class RoomAvailabilitySeeder implements CommandLineRunner {

    private final RoomAvailabilityRepository roomAvailabilityRepository;
    private final RoomUnitRepository roomUnitRepository;
    private final RoomRepository roomRepository;

    private static final String AUTO_SEED_NOTE = "Generated from room-unit inventory";

    /** Jumlah hari ke depan yang dibuatkan catatan ketersediaan. */
    @Value("${app.seeder.availability-days:365}")
    private int seedDays;

    @Override
    public void run(String... args) {
        List<Room> allRooms = roomRepository.findAll();
        if (allRooms.isEmpty()) {
            log.warn("[Seeder] No rooms found, skipping availability seed");
            return;
        }

        LocalDate startDate = LocalDate.now();
        LocalDate endDate = startDate.plusDays(Math.max(1, seedDays) - 1L);
        List<RoomAvailability> recordsToSave = new ArrayList<>();
        int createdCount = 0;
        int repairedCount = 0;

        for (Room room : allRooms) {
            if (room.getStatus() == com.room_service.room.model.room.RoomStatus.DELETED) {
                continue;
            }

            int totalInventory = (int) roomUnitRepository.countByRoom_IdAndStatusNot(
                    room.getId(), RoomUnitStatus.DELETED);

            if (totalInventory == 0) {
                log.warn("[Seeder] Room '{}' (ID: {}) has no active units, skipping", room.getRoomName(), room.getId());
                continue;
            }

            int maintenanceInventory = (int) roomUnitRepository.countByRoom_IdAndStatusIn(
                    room.getId(),
                    EnumSet.of(RoomUnitStatus.MAINTENANCE, RoomUnitStatus.OUT_OF_ORDER));
            int availableInventory = Math.max(0, totalInventory - maintenanceInventory);
            RoomAvailabilityStatus generatedStatus = resolveStatus(
                    totalInventory, availableInventory, maintenanceInventory);

            Map<LocalDate, RoomAvailability> existingByDate = new HashMap<>();
            roomAvailabilityRepository
                    .findByRoom_IdAndAvailabilityDateBetweenOrderByAvailabilityDateAsc(
                            room.getId(), startDate, endDate)
                    .forEach(existing -> existingByDate.put(existing.getAvailabilityDate(), existing));

            for (int i = 0; i < Math.max(1, seedDays); i++) {
                LocalDate date = startDate.plusDays(i);
                RoomAvailability existing = existingByDate.get(date);
                if (existing == null) {
                    recordsToSave.add(RoomAvailability.builder()
                            .room(room)
                            .availabilityDate(date)
                            .totalInventory(totalInventory)
                            .availableInventory(availableInventory)
                            .reservedInventory(0)
                            .maintenanceInventory(maintenanceInventory)
                            .status(generatedStatus)
                            .notes(AUTO_SEED_NOTE)
                            .build());
                    createdCount++;
                    continue;
                }

                if (isSafeGeneratedRow(existing)
                        && needsRefresh(existing, totalInventory, availableInventory,
                                maintenanceInventory, generatedStatus)) {
                    existing.setTotalInventory(totalInventory);
                    existing.setAvailableInventory(availableInventory);
                    existing.setMaintenanceInventory(maintenanceInventory);
                    existing.setStatus(generatedStatus);
                    existing.setNotes(AUTO_SEED_NOTE);
                    recordsToSave.add(existing);
                    repairedCount++;
                }
            }
        }

        if (!recordsToSave.isEmpty()) {
            roomAvailabilityRepository.saveAll(recordsToSave);
        }
        log.info("[Seeder] Availability window ready for {} rooms through {} (created={}, repaired={})",
                allRooms.size(), endDate, createdCount, repairedCount);
    }

    private boolean isSafeGeneratedRow(RoomAvailability row) {
        if (row.getReservedInventory() != 0) {
            return false;
        }
        if (AUTO_SEED_NOTE.equals(row.getNotes())) {
            return true;
        }
        // Recognise the old three-day demo seed without touching manual rows
        // that already carry notes or a non-trivial inventory allocation.
        return row.getNotes() == null
                && row.getMaintenanceInventory() == 0
                && row.getAvailableInventory().equals(row.getTotalInventory());
    }

    private boolean needsRefresh(
            RoomAvailability row,
            int totalInventory,
            int availableInventory,
            int maintenanceInventory,
            RoomAvailabilityStatus status) {
        return !AUTO_SEED_NOTE.equals(row.getNotes())
                || row.getTotalInventory() != totalInventory
                || row.getAvailableInventory() != availableInventory
                || row.getMaintenanceInventory() != maintenanceInventory
                || row.getStatus() != status;
    }

    private RoomAvailabilityStatus resolveStatus(
            int totalInventory,
            int availableInventory,
            int maintenanceInventory) {
        if (availableInventory <= 0) {
            return maintenanceInventory >= totalInventory
                    ? RoomAvailabilityStatus.MAINTENANCE
                    : RoomAvailabilityStatus.SOLD_OUT;
        }
        int limitedThreshold = Math.max(1, (int) Math.ceil(totalInventory * 0.2));
        return availableInventory <= limitedThreshold
                ? RoomAvailabilityStatus.LIMITED
                : RoomAvailabilityStatus.AVAILABLE;
    }
}
