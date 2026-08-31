package com.room_service.room.seeder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import com.room_service.room.model.roomUnit.RoomUnit;
import com.room_service.room.model.roomUnit.RoomUnitStatus;
import com.room_service.room.repository.RoomRepository;
import com.room_service.room.repository.RoomUnitRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Seeder untuk tabel {@code room_units}.
 *
 * <p>Berjalan setelah {@link RoomSeeder} (@Order 3). Untuk setiap kamar,
 * membuat unit fisik (nomor kamar nyata seperti "101", "202", dst) dengan
 * pola per tipe kamar. Misalnya Standard Room → beberapa unit, Presidential
 * Suite → satu unit eksklusif.</p>
 *
 * <p>Menambah hanya nomor unit yang belum pernah ada, termasuk unit berstatus
 * DELETED, agar unique constraint tidak dilanggar saat seeder dijalankan ulang.
 * Kamar dengan tipe yang tidak dikenal akan dilewati (logged as warning).</p>
 */
@Component
@ConditionalOnProperty(name = "app.seeder.enabled", havingValue = "true")
@Order(3)
@RequiredArgsConstructor
@Slf4j
public class RoomUnitSeeder implements CommandLineRunner {

    private final RoomUnitRepository roomUnitRepository;
    private final RoomRepository roomRepository;
    private final JdbcTemplate jdbcTemplate;

    /**
     * Entry point seeder: buat unit untuk semua kamar yang ada.
     */
    @Override
    public void run(String... args) {
        List<Map<String, Object>> roomRows = jdbcTemplate.queryForList(
                "SELECT id, room_name, hotel_id FROM rooms ORDER BY hotel_id, id");

        if (roomRows.isEmpty()) {
            log.warn("[Seeder] No rooms found, skipping room unit seed");
            return;
        }

        List<RoomUnit> allUnits = new ArrayList<>();

        for (Map<String, Object> row : roomRows) {
            Long roomId = ((Number) row.get("id")).longValue();
            String roomName = (String) row.get("room_name");

            var roomEntity = roomRepository.findById(roomId).orElse(null);
            if (roomEntity == null) continue;

            List<UnitSeed> seeds = getSeedData(roomName);
            if (seeds == null) continue;

            for (UnitSeed s : seeds) {
                if (roomUnitRepository.existsByRoom_IdAndRoomNumberIgnoreCase(
                        roomId, s.roomNumber)) {
                    continue;
                }
                allUnits.add(RoomUnit.builder()
                        .room(roomEntity)
                        .roomNumber(s.roomNumber)
                        .floor(s.floor)
                        .status(s.status)
                        .notes(s.notes)
                        .build());
            }
        }

        if (!allUnits.isEmpty()) {
            roomUnitRepository.saveAll(allUnits);
        }
        log.info("[Seeder] Seeded {} room units across {} rooms", allUnits.size(), roomRows.size());
    }

    /**
     * Menentukan daftar unit (nomor kamar, lantai, status) untuk sebuah tipe kamar.
     * Mengembalikan {@code null} jika tipe kamar tidak dikenal.
     */
    private static List<UnitSeed> getSeedData(String name) {
        return switch (name) {
            case "Standard Room" -> standardUnits();
            case "Deluxe Room" -> deluxeUnits();
            case "Executive Room" -> executiveUnits();
            case "Junior Suite" -> juniorSuiteUnits();
            case "Executive Suite" -> executiveSuiteUnits();
            case "Presidential Suite" -> presidentialUnits();
            case "Garden View Room" -> gardenViewUnits();
            case "Ocean View Room" -> oceanViewUnits();
            case "Ocean Front Room" -> oceanFrontUnits();
            case "Club Room" -> clubUnits();
            case "Ocean Suite" -> oceanSuiteUnits();
            case "Cliff Cottage" -> cliffCottageUnits();
            case "Tentrem Room" -> tentremRoomUnits();
            case "Deluxe Tentrem" -> deluxeTentremUnits();
            case "Tentrem Suite" -> tentremSuiteUnits();
            case "Prawira Suite" -> prawiraSuiteUnits();
            case "Prambanan Suite" -> prambananSuiteUnits();
            case "Garden Villa" -> gardenVillaUnits();
            case "Ocean Villa" -> oceanVillaUnits();
            case "Pool Villa" -> poolVillaUnits();
            case "Beach Villa" -> beachVillaUnits();
            case "Royal Villa" -> royalVillaUnits();
            case "Sunset Villa" -> sunsetVillaUnits();
            case "Garden Suite" -> gardenSuiteUnits();
            case "Borobudur Suite" -> borobudurSuiteUnits();
            case "Family Suite" -> familySuiteUnits();
            case "Plataran Suite" -> plataranSuiteUnits();
            case "Cetho Suite" -> cethoSuiteUnits();
            case "Panataran Suite" -> panataranSuiteUnits();
            case "Superior Room" -> superiorUnits();
            case "Convention Suite" -> conventionSuiteUnits();
            case "Premier Room" -> premierUnits();
            case "Grand Deluxe Room" -> grandDeluxeUnits();
            case "Kempinski Suite" -> kempinskiSuiteUnits();
            case "Valley Room" -> valleyRoomUnits();
            case "River Villa" -> riverVillaUnits();
            case "Maya Suite" -> mayaSuiteUnits();
            case "Plantation Suite" -> plantationSuiteUnits();
            case "Ludovico Suite" -> ludovicoSuiteUnits();
            case "Westin Suite" -> westinUnits();
            default -> {
                log.warn("[Seeder] Unknown room type '{}', skipping", name);
                yield null;
            }
        };
    }

    /**
     * Data satu unit kamar: nomor kamar, lantai, status, dan catatan.
     */
    record UnitSeed(String roomNumber, Integer floor, RoomUnitStatus status, String notes) {}

    private static List<UnitSeed> standardUnits() {
        return List.of(
                new UnitSeed("101", 1, RoomUnitStatus.AVAILABLE, "Near elevator"),
                new UnitSeed("102", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("103", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("104", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("105", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("106", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("107", 1, RoomUnitStatus.OUT_OF_ORDER, "AC under maintenance"),
                new UnitSeed("108", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("109", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("110", 1, RoomUnitStatus.AVAILABLE, ""));
    }

    private static List<UnitSeed> deluxeUnits() {
        return List.of(
                new UnitSeed("201", 2, RoomUnitStatus.AVAILABLE, "City view"),
                new UnitSeed("202", 2, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("203", 2, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("204", 2, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("205", 2, RoomUnitStatus.MAINTENANCE, "Painting in progress"),
                new UnitSeed("206", 2, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("207", 2, RoomUnitStatus.AVAILABLE, "Quiet zone"),
                new UnitSeed("208", 2, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("209", 2, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("210", 2, RoomUnitStatus.AVAILABLE, ""));
    }

    private static List<UnitSeed> executiveUnits() {
        return List.of(
                new UnitSeed("301", 3, RoomUnitStatus.AVAILABLE, "Access to executive lounge"),
                new UnitSeed("302", 3, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("303", 3, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("304", 3, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("305", 3, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("306", 3, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("307", 3, RoomUnitStatus.AVAILABLE, "Corner room"),
                new UnitSeed("308", 3, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("309", 3, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("310", 3, RoomUnitStatus.AVAILABLE, ""));
    }

    private static List<UnitSeed> juniorSuiteUnits() {
        return List.of(
                new UnitSeed("401", 4, RoomUnitStatus.AVAILABLE, "Separate living area"),
                new UnitSeed("402", 4, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("403", 4, RoomUnitStatus.AVAILABLE, "Good for families"),
                new UnitSeed("404", 4, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("405", 4, RoomUnitStatus.AVAILABLE, ""));
    }

    private static List<UnitSeed> executiveSuiteUnits() {
        return List.of(
                new UnitSeed("501", 5, RoomUnitStatus.AVAILABLE, "Work desk & dining area"),
                new UnitSeed("502", 5, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("503", 5, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("504", 5, RoomUnitStatus.MAINTENANCE, "Plumbing issue"),
                new UnitSeed("505", 5, RoomUnitStatus.AVAILABLE, ""));
    }

    private static List<UnitSeed> presidentialUnits() {
        return List.of(
                new UnitSeed("601", 6, RoomUnitStatus.AVAILABLE, "Butler service included"),
                new UnitSeed("602", 6, RoomUnitStatus.AVAILABLE, ""));
    }

    private static List<UnitSeed> gardenViewUnits() {
        return List.of(
                new UnitSeed("101", 1, RoomUnitStatus.AVAILABLE, "Garden access"),
                new UnitSeed("102", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("103", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("104", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("105", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("106", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("107", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("108", 1, RoomUnitStatus.AVAILABLE, ""));
    }

    private static List<UnitSeed> oceanViewUnits() {
        return List.of(
                new UnitSeed("201", 2, RoomUnitStatus.AVAILABLE, "Ocean view balcony"),
                new UnitSeed("202", 2, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("203", 2, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("204", 2, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("205", 2, RoomUnitStatus.AVAILABLE, "Best sunset view"),
                new UnitSeed("206", 2, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("207", 2, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("208", 2, RoomUnitStatus.AVAILABLE, ""));
    }

    private static List<UnitSeed> oceanFrontUnits() {
        return List.of(
                new UnitSeed("301", 3, RoomUnitStatus.AVAILABLE, "Direct beach access"),
                new UnitSeed("302", 3, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("303", 3, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("304", 3, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("305", 3, RoomUnitStatus.AVAILABLE, ""));
    }

    private static List<UnitSeed> clubUnits() {
        return List.of(
                new UnitSeed("401", 4, RoomUnitStatus.AVAILABLE, "Access to executive lounge"),
                new UnitSeed("402", 4, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("403", 4, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("404", 4, RoomUnitStatus.OUT_OF_ORDER, "Renovation"),
                new UnitSeed("405", 4, RoomUnitStatus.AVAILABLE, ""));
    }

    private static List<UnitSeed> oceanSuiteUnits() {
        return List.of(
                new UnitSeed("501", 5, RoomUnitStatus.AVAILABLE, "Living room with ocean panorama"),
                new UnitSeed("502", 5, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("503", 5, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("504", 5, RoomUnitStatus.AVAILABLE, "VIP access included"));
    }

    private static List<UnitSeed> cliffCottageUnits() {
        return List.of(
                new UnitSeed("C01", 1, RoomUnitStatus.AVAILABLE, "Private infinity pool"),
                new UnitSeed("C02", 1, RoomUnitStatus.AVAILABLE, ""));
    }

    private static List<UnitSeed> tentremRoomUnits() {
        return List.of(
                new UnitSeed("101", 1, RoomUnitStatus.AVAILABLE, "Javanese classic decor"),
                new UnitSeed("102", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("103", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("104", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("105", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("106", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("107", 1, RoomUnitStatus.AVAILABLE, "Garden view"),
                new UnitSeed("108", 1, RoomUnitStatus.AVAILABLE, ""));
    }

    private static List<UnitSeed> deluxeTentremUnits() {
        return List.of(
                new UnitSeed("201", 2, RoomUnitStatus.AVAILABLE, "Bathtub & garden view"),
                new UnitSeed("202", 2, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("203", 2, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("204", 2, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("205", 2, RoomUnitStatus.AVAILABLE, ""));
    }

    private static List<UnitSeed> tentremSuiteUnits() {
        return List.of(
                new UnitSeed("301", 3, RoomUnitStatus.AVAILABLE, "Separate living room"),
                new UnitSeed("302", 3, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("303", 3, RoomUnitStatus.AVAILABLE, "Pool view"),
                new UnitSeed("304", 3, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("305", 3, RoomUnitStatus.AVAILABLE, ""));
    }

    private static List<UnitSeed> prawiraSuiteUnits() {
        return List.of(
                new UnitSeed("401", 4, RoomUnitStatus.AVAILABLE, "Private workspace & dining"),
                new UnitSeed("402", 4, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("403", 4, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("404", 4, RoomUnitStatus.MAINTENANCE, "AC replacement"));
    }

    private static List<UnitSeed> prambananSuiteUnits() {
        return List.of(
                new UnitSeed("501", 5, RoomUnitStatus.AVAILABLE, "Temple view & infinity pool"),
                new UnitSeed("502", 5, RoomUnitStatus.AVAILABLE, ""));
    }

    private static List<UnitSeed> gardenVillaUnits() {
        return List.of(
                new UnitSeed("V01", 1, RoomUnitStatus.AVAILABLE, "Tropical garden"),
                new UnitSeed("V02", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("V03", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("V04", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("V05", 1, RoomUnitStatus.AVAILABLE, ""));
    }

    private static List<UnitSeed> oceanVillaUnits() {
        return List.of(
                new UnitSeed("OV01", 1, RoomUnitStatus.AVAILABLE, "Oceanfront villa"),
                new UnitSeed("OV02", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("OV03", 1, RoomUnitStatus.AVAILABLE, "Private deck"),
                new UnitSeed("OV04", 1, RoomUnitStatus.AVAILABLE, ""));
    }

    private static List<UnitSeed> poolVillaUnits() {
        return List.of(
                new UnitSeed("P01", 1, RoomUnitStatus.AVAILABLE, "Private pool"),
                new UnitSeed("P02", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("P03", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("P04", 1, RoomUnitStatus.AVAILABLE, ""));
    }

    private static List<UnitSeed> beachVillaUnits() {
        return List.of(
                new UnitSeed("B01", 1, RoomUnitStatus.AVAILABLE, "Direct beach access"),
                new UnitSeed("B02", 1, RoomUnitStatus.AVAILABLE, "Sunset view"),
                new UnitSeed("B03", 1, RoomUnitStatus.AVAILABLE, ""));
    }

    private static List<UnitSeed> royalVillaUnits() {
        return List.of(
                new UnitSeed("R01", 1, RoomUnitStatus.AVAILABLE, "Butler service & private pool"),
                new UnitSeed("R02", 1, RoomUnitStatus.AVAILABLE, ""));
    }

    private static List<UnitSeed> sunsetVillaUnits() {
        return List.of(
                new UnitSeed("S01", 1, RoomUnitStatus.AVAILABLE, "Best sunset spot"),
                new UnitSeed("S02", 1, RoomUnitStatus.AVAILABLE, "Rooftop terrace"));
    }

    private static List<UnitSeed> gardenSuiteUnits() {
        return List.of(
                new UnitSeed("101", 1, RoomUnitStatus.AVAILABLE, "Javanese-style garden"),
                new UnitSeed("102", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("103", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("104", 1, RoomUnitStatus.AVAILABLE, ""));
    }

    private static List<UnitSeed> borobudurSuiteUnits() {
        return List.of(
                new UnitSeed("201", 2, RoomUnitStatus.AVAILABLE, "Borobudur sunrise view"),
                new UnitSeed("202", 2, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("203", 2, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("204", 2, RoomUnitStatus.AVAILABLE, ""));
    }

    private static List<UnitSeed> familySuiteUnits() {
        return List.of(
                new UnitSeed("301", 3, RoomUnitStatus.AVAILABLE, "2 bedrooms & play area"),
                new UnitSeed("302", 3, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("303", 3, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("304", 3, RoomUnitStatus.AVAILABLE, ""));
    }

    private static List<UnitSeed> plataranSuiteUnits() {
        return List.of(
                new UnitSeed("401", 4, RoomUnitStatus.AVAILABLE, "Valley view & dining room"),
                new UnitSeed("402", 4, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("403", 4, RoomUnitStatus.AVAILABLE, ""));
    }

    private static List<UnitSeed> cethoSuiteUnits() {
        return List.of(
                new UnitSeed("501", 5, RoomUnitStatus.AVAILABLE, "Antique Javanese furniture"),
                new UnitSeed("502", 5, RoomUnitStatus.AVAILABLE, ""));
    }

    private static List<UnitSeed> panataranSuiteUnits() {
        return List.of(
                new UnitSeed("601", 6, RoomUnitStatus.AVAILABLE, "Private pool & 360 view"),
                new UnitSeed("602", 6, RoomUnitStatus.MAINTENANCE, "Pool cleaning"));
    }

    private static List<UnitSeed> superiorUnits() {
        return List.of(
                new UnitSeed("101", 1, RoomUnitStatus.AVAILABLE, "Sea view seating area"),
                new UnitSeed("102", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("103", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("104", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("105", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("106", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("107", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("108", 1, RoomUnitStatus.AVAILABLE, ""));
    }

    private static List<UnitSeed> conventionSuiteUnits() {
        return List.of(
                new UnitSeed("901", 9, RoomUnitStatus.AVAILABLE, "Private meeting room"),
                new UnitSeed("902", 9, RoomUnitStatus.AVAILABLE, ""));
    }

    private static List<UnitSeed> premierUnits() {
        return List.of(
                new UnitSeed("101", 1, RoomUnitStatus.AVAILABLE, "Thamrin view"),
                new UnitSeed("102", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("103", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("104", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("105", 1, RoomUnitStatus.AVAILABLE, ""));
    }

    private static List<UnitSeed> grandDeluxeUnits() {
        return List.of(
                new UnitSeed("201", 2, RoomUnitStatus.AVAILABLE, "Sitting area & city view"),
                new UnitSeed("202", 2, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("203", 2, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("204", 2, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("205", 2, RoomUnitStatus.AVAILABLE, ""));
    }

    private static List<UnitSeed> kempinskiSuiteUnits() {
        return List.of(
                new UnitSeed("301", 3, RoomUnitStatus.AVAILABLE, "Bundaran HI view"),
                new UnitSeed("302", 3, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("303", 3, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("304", 3, RoomUnitStatus.AVAILABLE, ""));
    }

    private static List<UnitSeed> valleyRoomUnits() {
        return List.of(
                new UnitSeed("101", 1, RoomUnitStatus.AVAILABLE, "Petanu River valley view"),
                new UnitSeed("102", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("103", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("104", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("105", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("106", 1, RoomUnitStatus.AVAILABLE, ""));
    }

    private static List<UnitSeed> riverVillaUnits() {
        return List.of(
                new UnitSeed("RV01", 1, RoomUnitStatus.AVAILABLE, "Riverfront & outdoor shower"),
                new UnitSeed("RV02", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("RV03", 1, RoomUnitStatus.AVAILABLE, ""));
    }

    private static List<UnitSeed> mayaSuiteUnits() {
        return List.of(
                new UnitSeed("MS01", 1, RoomUnitStatus.AVAILABLE, "Rice terrace view"),
                new UnitSeed("MS02", 1, RoomUnitStatus.AVAILABLE, ""),
                new UnitSeed("MS03", 1, RoomUnitStatus.AVAILABLE, ""));
    }

    private static List<UnitSeed> plantationSuiteUnits() {
        return List.of(
                new UnitSeed("PS01", 1, RoomUnitStatus.AVAILABLE, "Teakwood interior & private pool"),
                new UnitSeed("PS02", 1, RoomUnitStatus.AVAILABLE, ""));
    }

    private static List<UnitSeed> ludovicoSuiteUnits() {
        return List.of(
                new UnitSeed("LS01", 1, RoomUnitStatus.AVAILABLE, "Infinity pool & 2 bedrooms"),
                new UnitSeed("LS02", 1, RoomUnitStatus.AVAILABLE, ""));
    }

    private static List<UnitSeed> westinUnits() {
        return List.of(
                new UnitSeed("W01", 1, RoomUnitStatus.AVAILABLE, "Panoramic city view"),
                new UnitSeed("W02", 1, RoomUnitStatus.AVAILABLE, ""));
    }
}
