package com.room_service.room.seeder;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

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
 * menghasilkan catatan ketersediaan beberapa hari ke depan ({@code SEED_DAYS})
 * dengan inventaris penuh {@link RoomAvailabilityStatus#AVAILABLE}
 * (reserved/maintenance = 0).</p>
 *
 * <p>Hanya berjalan jika tabel {@code room_availabilities} masih kosong.
 * Kamar tanpa unit aktif dilewati (logged as warning).</p>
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

    /** Jumlah hari ke depan yang dibuatkan catatan ketersediaan. */
    private static final int SEED_DAYS = 3;
    private static final LocalDate START_DATE = LocalDate.now();

    @Override
    public void run(String... args) {
        if (roomAvailabilityRepository.count() > 0) {
            log.info("[Seeder] Room availability already exists, skipping");
            return;
        }

        List<Room> allRooms = roomRepository.findAll();
        if (allRooms.isEmpty()) {
            log.warn("[Seeder] No rooms found, skipping availability seed");
            return;
        }

        List<RoomAvailability> allRecords = new ArrayList<>();

        for (Room room : allRooms) {
            int totalInventory = (int) roomUnitRepository.countByRoom_IdAndStatusNot(
                    room.getId(), RoomUnitStatus.DELETED);

            if (totalInventory == 0) {
                log.warn("[Seeder] Room '{}' (ID: {}) has no active units, skipping", room.getRoomName(), room.getId());
                continue;
            }

            for (int i = 0; i < SEED_DAYS; i++) {
                LocalDate date = START_DATE.plusDays(i);
                allRecords.add(RoomAvailability.builder()
                        .room(room)
                        .availabilityDate(date)
                        .totalInventory(totalInventory)
                        .availableInventory(totalInventory)
                        .reservedInventory(0)
                        .maintenanceInventory(0)
                        .status(RoomAvailabilityStatus.AVAILABLE)
                        .notes(null)
                        .build());
            }
        }

        roomAvailabilityRepository.saveAll(allRecords);
        log.info("[Seeder] Seeded {} availability records for {} rooms ({} days each, all AVAILABLE)",
                allRecords.size(), allRooms.size(), SEED_DAYS);
    }
}
