package com.room_service.room.seeder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import com.room_service.room.model.room.Room;
import com.room_service.room.model.room_composition.RoomAreaType;
import com.room_service.room.model.room_composition.RoomComposition;
import com.room_service.room.model.room_composition.RoomItemType;
import com.room_service.room.repository.RoomCompositionRepository;
import com.room_service.room.repository.RoomRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Seeder untuk tabel {@code room_compositions}.
 *
 * <p>Berjalan setelah seeder room (@Order 7). Membuat komposisi kamar
 * (bedroom, bathroom, living room, balcony) untuk setiap kamar berdasarkan
 * jumlah tempat tidur. Suite/Villa/Cottage mendapat ekstra living room,
 * bathtub, dan balcony.</p>
 *
 * <p>Menambah komposisi hanya untuk kamar yang belum memiliki data komposisi,
 * sehingga aman dijalankan ulang ketika hotel dan kamar baru ditambahkan.</p>
 */
@Component
@ConditionalOnProperty(name = "app.seeder.enabled", havingValue = "true")
@Order(7)
@RequiredArgsConstructor
@Slf4j
public class RoomCompositionSeeder implements CommandLineRunner {

    private final RoomCompositionRepository roomCompositionRepository;
    private final RoomRepository roomRepository;
    private final JdbcTemplate jdbcTemplate;

    /**
     * Entry point seeder: buat komposisi untuk semua kamar.
     */
    @Override
    public void run(String... args) {
        List<Map<String, Object>> roomRows = jdbcTemplate.queryForList(
                "SELECT id, room_name, capacity_adult, total_beds FROM rooms ORDER BY hotel_id, id");

        if (roomRows.isEmpty()) {
            log.warn("[Seeder] No rooms found, skipping room composition seed");
            return;
        }

        List<RoomComposition> allCompositions = new ArrayList<>();
        int seededRooms = 0;

        for (Map<String, Object> row : roomRows) {
            Long roomId = ((Number) row.get("id")).longValue();
            String roomName = (String) row.get("room_name");
            int totalBeds = ((Number) row.get("total_beds")).intValue();

            if (roomCompositionRepository.existsByRoom_Id(roomId)) {
                continue;
            }

            Room room = roomRepository.findById(roomId).orElse(null);
            if (room == null) {
                continue;
            }

            allCompositions.addAll(buildCompositions(room, roomName, totalBeds));
            seededRooms++;
        }

        roomCompositionRepository.saveAll(allCompositions);
        log.info("[Seeder] Seeded {} room compositions for {} new rooms",
                allCompositions.size(), seededRooms);
    }

    /**
     * Membangun daftar komposisi untuk satu kamar berdasarkan nama dan jumlah bed.
     */
    private List<RoomComposition> buildCompositions(Room room, String roomName, int totalBeds) {
        String name = roomName.toLowerCase();
        List<RoomComposition> items = new ArrayList<>();
        int order = 0;

        // Kamar tidur
        int kingBeds = totalBeds >= 2 ? totalBeds - 1 : 0;
        int singleBeds = totalBeds >= 2 ? 1 : totalBeds;

        if (kingBeds > 0) {
            items.add(composition(room, RoomAreaType.BEDROOM, "Bedroom", RoomItemType.KING_BED, kingBeds,
                    false, ++order, "Main bedroom with king bed"));
        }
        if (singleBeds > 0 && totalBeds > 1) {
            items.add(composition(room, RoomAreaType.BEDROOM, "Bedroom", RoomItemType.SINGLE_BED, singleBeds,
                    false, ++order, "Additional single bed"));
        } else if (totalBeds == 1) {
            items.add(composition(room, RoomAreaType.BEDROOM, "Bedroom", RoomItemType.SINGLE_BED, 1,
                    false, ++order, "Bedroom with single bed"));
        }

        // Kamar mandi
        items.add(composition(room, RoomAreaType.BATHROOM, "Bathroom", RoomItemType.SHOWER, 1,
                false, ++order, "En-suite bathroom with shower"));
        items.add(composition(room, RoomAreaType.BATHROOM, "Bathroom", RoomItemType.TOILET, 1,
                false, ++order, "En-suite toilet"));
        items.add(composition(room, RoomAreaType.BATHROOM, "Bathroom", RoomItemType.SINK, 1,
                false, ++order, "En-suite sink"));

        // Suite/Villa mendapat bathtub
        if (name.contains("suite") || name.contains("villa") || name.contains("cottage")) {
            items.add(composition(room, RoomAreaType.BATHROOM, "Bathroom", RoomItemType.BATHTUB, 1,
                    true, ++order, "Premium bathtub"));
        }

        // Suite/Villa mendapat ruang tamu
        if (name.contains("suite") || name.contains("villa") || name.contains("cottage")
                || name.contains("executive") || name.contains("presidential")) {
            items.add(composition(room, RoomAreaType.LIVING_ROOM, "Living Room", RoomItemType.SOFA_BED, 1,
                    true, ++order, "Separate living area with sofa bed"));
        }

        // Villa dengan area outdoor
        if (name.contains("villa") || name.contains("beach") || name.contains("garden")) {
            items.add(composition(room, RoomAreaType.BALCONY, "Balcony", RoomItemType.NONE, 1,
                    true, ++order, "Private balcony with seating"));
        }

        return items;
    }

    private RoomComposition composition(Room room, RoomAreaType areaType, String label, RoomItemType itemType,
            int quantity, boolean isOptional, int displayOrder, String notes) {
        return RoomComposition.builder()
                .room(room)
                .areaType(areaType)
                .label(label)
                .itemType(itemType)
                .quantity(quantity)
                .isOptional(isOptional)
                .displayOrder(displayOrder)
                .notes(notes)
                .deleted(false)
                .build();
    }
}
