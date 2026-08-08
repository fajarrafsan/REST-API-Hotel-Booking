package com.room_service.room.seeder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import com.room_service.room.model.amenity.Amenity;
import com.room_service.room.model.room.Room;
import com.room_service.room.model.room_amenity.RoomAmenity;
import com.room_service.room.repository.AmenityRepository;
import com.room_service.room.repository.RoomAmenityRepository;
import com.room_service.room.repository.RoomRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Seeder untuk tabel {@code room_amenities}.
 *
 * <p>Berjalan setelah {@link AmenitySeeder} (@Order 6). Menghubungkan setiap
 * kamar dengan amenity dari katalog master. Semua kamar mendapat fasilitas
 * dasar; kamar bertipe Suite/Villa/Cottage mendapat fasilitas premium
 * (bathtub, minibar, Netflix, dll) dan fasilitas view sesuai tipe kamar.</p>
 *
 * <p>Hanya berjalan jika tabel {@code room_amenities} masih kosong.</p>
 */
@Component
@ConditionalOnProperty(name = "app.seeder.enabled", havingValue = "true")
@Order(6)
@RequiredArgsConstructor
@Slf4j
public class RoomAmenitySeeder implements CommandLineRunner {

    private final RoomAmenityRepository roomAmenityRepository;
    private final RoomRepository roomRepository;
    private final AmenityRepository amenityRepository;
    private final JdbcTemplate jdbcTemplate;

    /**
     * Entry point seeder: assign amenity untuk semua kamar.
     */
    @Override
    public void run(String... args) {
        if (roomAmenityRepository.count() > 0) {
            log.info("[Seeder] Room amenities already exist, skipping");
            return;
        }

        List<Map<String, Object>> roomRows = jdbcTemplate.queryForList(
                "SELECT id, room_name FROM rooms ORDER BY hotel_id, id");

        if (roomRows.isEmpty()) {
            log.warn("[Seeder] No rooms found, skipping room amenity seed");
            return;
        }

        List<RoomAmenity> allRoomAmenities = new ArrayList<>();
        int totalAssigned = 0;

        for (Map<String, Object> row : roomRows) {
            Long roomId = ((Number) row.get("id")).longValue();
            String roomName = (String) row.get("room_name");

            Room room = roomRepository.findById(roomId).orElse(null);
            if (room == null) {
                continue;
            }

            List<String> amenityNames = resolveAmenityNames(roomName);
            int displayOrder = 0;

            for (String amenityName : amenityNames) {
                Amenity amenity = amenityRepository.findByNameIgnoreCase(amenityName).orElse(null);
                if (amenity == null) {
                    continue;
                }
                if (roomAmenityRepository.existsByRoom_IdAndAmenity_Id(roomId, amenity.getId())) {
                    continue;
                }

                allRoomAmenities.add(RoomAmenity.builder()
                        .room(room)
                        .amenity(amenity)
                        .displayOrder(++displayOrder)
                        .build());
                totalAssigned++;
            }
        }

        roomAmenityRepository.saveAll(allRoomAmenities);
        log.info("[Seeder] Seeded {} room amenities across {} rooms", totalAssigned, roomRows.size());
    }

    /**
     * Menentukan daftar nama amenity untuk sebuah tipe kamar berdasarkan
     * pola nama (fasilitas dasar + tambahan premium/view).
     */
    private List<String> resolveAmenityNames(String roomName) {
        String name = roomName.toLowerCase();
        List<String> names = new ArrayList<>();

        // Semua room dapat fasilitas dasar
        names.add("Free Wi-Fi");
        names.add("Air Conditioning");
        names.add("Smart TV");
        names.add("Daily Housekeeping");
        names.add("Rain Shower");
        names.add("Hair Dryer");
        names.add("Safety Deposit Box");
        names.add("Smoke Detector");
        names.add("Fire Extinguisher");
        names.add("24-Hour Security");

        if (name.contains("ocean") || name.contains("beach") || name.contains("pool")) {
            names.add("Ocean View");
        }
        if (name.contains("garden") || name.contains("valley")) {
            names.add("Garden View");
        }
        if (name.contains("pool")) {
            names.add("Pool View");
        }
        if (name.contains("city")) {
            names.add("City View");
        }
        if (name.contains("breakfast") || name.contains("club")) {
            names.add("Breakfast Included");
        }

        // Suite & Villa dapat fasilitas premium
        if (name.contains("suite") || name.contains("villa") || name.contains("cottage")) {
            names.add("Bathtub");
            names.add("Coffee Machine");
            names.add("Minibar");
            names.add("Luxury Toiletries");
            names.add("Bathrobe & Slippers");
            names.add("Room Service");
            names.add("Netflix");
        }

        // VIP tier
        if (name.contains("presidential") || name.contains("royal") || name.contains("prawira")
                || name.contains("kempinski") || name.contains("ludovico")) {
            names.add("Board Games");
            names.add("Work Desk");
        }

        return names;
    }
}
