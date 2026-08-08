package com.room_service.room.seeder;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.room_service.room.model.room.Room;
import com.room_service.room.model.room_availability.RoomAvailability;
import com.room_service.room.model.room_availability.RoomAvailabilityStatus;
import com.room_service.room.repository.RoomAvailabilityRepository;
import com.room_service.room.repository.RoomRepository;
import com.room_service.room.repository.RoomUnitRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Seeder untuk tabel {@code room_availabilities}.
 *
 * <p>Berjalan setelah {@link RoomUnitSeeder} (@Order 4). Untuk setiap kamar,
 * menghasilkan catatan ketersediaan beberapa hari ke depan (SEED_DAYS) dengan
 * simulasi inventaris: dihitung dari unit AVAILABLE vs unit yang terpakai
 * (RESERVED/OCCUPIED/CLEANING/OUT_OF_ORDER/MAINTENANCE).</p>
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

    /**
     * Entry point seeder: buat catatan ketersediaan untuk semua kamar.
     */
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
                    room.getId(), com.room_service.room.model.roomUnit.RoomUnitStatus.DELETED);
            int unavailableCount = (int) roomUnitRepository.countByRoom_IdAndStatusIn(
                    room.getId(), List.of(
                            com.room_service.room.model.roomUnit.RoomUnitStatus.RESERVED,
                            com.room_service.room.model.roomUnit.RoomUnitStatus.OCCUPIED,
                            com.room_service.room.model.roomUnit.RoomUnitStatus.CLEANING,
                            com.room_service.room.model.roomUnit.RoomUnitStatus.OUT_OF_ORDER,
                            com.room_service.room.model.roomUnit.RoomUnitStatus.MAINTENANCE));

            if (totalInventory == 0) {
                log.warn("[Seeder] Room '{}' (ID: {}) has no active units, skipping", room.getRoomName(), room.getId());
                continue;
            }

            for (int i = 0; i < SEED_DAYS; i++) {
                LocalDate date = START_DATE.plusDays(i);
                DayOfWeek dow = date.getDayOfWeek();
                boolean isWeekend = dow == DayOfWeek.FRIDAY || dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY;
                boolean isHoliday = false;

                int reserved;
                int maintenance;
                RoomAvailabilityStatus status;

                if (i < 3) {
                    int minReserved = Math.max(0, isWeekend ? totalInventory - 2 : totalInventory - 3);
                    reserved = minReserved < totalInventory
                            ? ThreadLocalRandom.current().nextInt(minReserved, totalInventory + 1)
                            : totalInventory;
                    maintenance = 0;
                    status = reserved >= totalInventory ? RoomAvailabilityStatus.SOLD_OUT
                            : reserved > totalInventory - 3 ? RoomAvailabilityStatus.LIMITED
                                    : RoomAvailabilityStatus.AVAILABLE;
                } else if (date.getDayOfMonth() == 17 && date.getMonthValue() == 8) {
                    reserved = totalInventory;
                    maintenance = 0;
                    status = RoomAvailabilityStatus.SOLD_OUT;
                    isHoliday = true;
                } else if (date.getDayOfMonth() == 25 && date.getMonthValue() == 12) {
                    reserved = totalInventory;
                    maintenance = 0;
                    status = RoomAvailabilityStatus.SOLD_OUT;
                    isHoliday = true;
                } else if (date.getDayOfMonth() == 1 && date.getMonthValue() == 1) {
                    reserved = Math.max(0, totalInventory - 1);
                    maintenance = 0;
                    status = RoomAvailabilityStatus.LIMITED;
                    isHoliday = true;
                } else if (date.getDayOfMonth() >= 24 && date.getDayOfMonth() <= 31 && date.getMonthValue() == 12) {
                    reserved = totalInventory - ThreadLocalRandom.current().nextInt(0, 3);
                    maintenance = 0;
                    status = reserved >= totalInventory ? RoomAvailabilityStatus.SOLD_OUT
                            : RoomAvailabilityStatus.LIMITED;
                    isHoliday = true;
                } else if (isWeekend) {
                    int var = ThreadLocalRandom.current().nextInt(0, Math.min(4, totalInventory));
                    reserved = Math.min(totalInventory, var);
                    maintenance = ThreadLocalRandom.current().nextInt(0, 2);
                    int totalUsed = reserved + maintenance;
                    if (totalUsed >= totalInventory) {
                        status = RoomAvailabilityStatus.SOLD_OUT;
                    } else if (totalUsed > totalInventory - 3) {
                        status = RoomAvailabilityStatus.LIMITED;
                    } else {
                        status = RoomAvailabilityStatus.AVAILABLE;
                    }
                } else {
                    int reservedVar = ThreadLocalRandom.current().nextInt(0, Math.min(3, totalInventory + 1));
                    reserved = Math.min(totalInventory, reservedVar);

                    if (ThreadLocalRandom.current().nextInt(100) < 8) {
                        int remaining = totalInventory - reserved;
                        maintenance = remaining > 0
                                ? ThreadLocalRandom.current().nextInt(1, Math.min(3, remaining) + 1)
                                : 1;
                    } else {
                        maintenance = 0;
                    }

                    int totalUsed = reserved + maintenance;
                    if (totalUsed >= totalInventory) {
                        status = RoomAvailabilityStatus.SOLD_OUT;
                    } else if (maintenance > 0 && maintenance >= totalInventory - reserved) {
                        status = RoomAvailabilityStatus.MAINTENANCE;
                    } else if (totalUsed > totalInventory - 3) {
                        status = RoomAvailabilityStatus.LIMITED;
                    } else {
                        status = RoomAvailabilityStatus.AVAILABLE;
                    }
                }

                maintenance = Math.max(maintenance, unavailableCount);
                reserved = Math.min(reserved, totalInventory - maintenance);
                int available = totalInventory - reserved - maintenance;
                if (available < 0)
                    available = 0;

                if (maintenance >= totalInventory) {
                    status = RoomAvailabilityStatus.MAINTENANCE;
                } else if (available == 0 && maintenance > 0) {
                    status = RoomAvailabilityStatus.MAINTENANCE;
                } else if (available == 0 && reserved > 0) {
                    status = RoomAvailabilityStatus.SOLD_OUT;
                } else if (available < totalInventory) {
                    status = RoomAvailabilityStatus.LIMITED;
                } else {
                    status = RoomAvailabilityStatus.AVAILABLE;
                }

                String notes = "";
                if (isHoliday)
                    notes = "Holiday season — high demand";
                else if (status == RoomAvailabilityStatus.MAINTENANCE)
                    notes = "Scheduled maintenance";
                else if (status == RoomAvailabilityStatus.SOLD_OUT)
                    notes = "Fully booked";
                else if (isWeekend && status == RoomAvailabilityStatus.LIMITED)
                    notes = "Weekend — limited availability";
                else if (reserved > 0)
                    notes = "";

                allRecords.add(RoomAvailability.builder()
                        .room(room)
                        .availabilityDate(date)
                        .totalInventory(totalInventory)
                        .availableInventory(available)
                        .reservedInventory(reserved)
                        .maintenanceInventory(maintenance)
                        .status(status)
                        .notes(notes)
                        .build());
            }
        }

        roomAvailabilityRepository.saveAll(allRecords);
        log.info("[Seeder] Seeded {} availability records for {} rooms ({} days each)",
                allRecords.size(), allRooms.size(), SEED_DAYS);
    }
}