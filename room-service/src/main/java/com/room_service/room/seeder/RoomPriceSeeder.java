package com.room_service.room.seeder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import com.room_service.room.model.room.Room;
import com.room_service.room.model.room_price.RoomPrice;
import com.room_service.room.model.room_price.RoomPriceStatus;
import com.room_service.room.repository.RoomPriceRepository;
import com.room_service.room.repository.RoomRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Seeder untuk tabel {@code room_prices}.
 *
 * <p>Berjalan setelah seeder room (@Order 8). Membuat harga khusus (override)
 * untuk setiap kamar pada periode high season: libur akhir tahun, malam
 * Tahun Baru, dan hari libur 17 Agustus. Multiplier harga ditentukan dari
 * tipe kamar (presidential/royal = 2.5x, suite/villa = 2.0x, dst).</p>
 *
 * <p>Menambah harga musiman hanya untuk kamar yang belum memiliki data harga,
 * sehingga aman dijalankan ulang ketika hotel dan kamar baru ditambahkan.</p>
 */
@Component
@ConditionalOnProperty(name = "app.seeder.enabled", havingValue = "true")
@Order(8)
@RequiredArgsConstructor
@Slf4j
public class RoomPriceSeeder implements CommandLineRunner {

    private final RoomPriceRepository roomPriceRepository;
    private final RoomRepository roomRepository;
    private final JdbcTemplate jdbcTemplate;

    /** Acuan tanggal untuk menentukan tahun pada periode high season. */
    private static final LocalDate NOW = LocalDate.now();

    /**
     * Entry point seeder: buat harga override untuk semua kamar.
     */
    @Override
    public void run(String... args) {
        // Ambil semua kamar beserta harga dasarnya
        List<Map<String, Object>> roomRows = jdbcTemplate.queryForList(
                "SELECT id, room_name, base_price FROM rooms ORDER BY hotel_id, id");

        if (roomRows.isEmpty()) {
            log.warn("[Seeder] No rooms found, skipping room price seed");
            return;
        }

        List<RoomPrice> allPrices = new ArrayList<>();
        int seededRooms = 0;

        for (Map<String, Object> row : roomRows) {
            Long roomId = ((Number) row.get("id")).longValue();
            String roomName = (String) row.get("room_name");
            BigDecimal basePrice = new BigDecimal(row.get("base_price").toString());

            if (roomPriceRepository.existsByRoom_Id(roomId)) {
                continue;
            }

            Room room = roomRepository.findById(roomId).orElse(null);
            if (room == null) {
                continue;
            }

            allPrices.addAll(buildPrices(room, roomName, basePrice));
            seededRooms++;
        }

        roomPriceRepository.saveAll(allPrices);
        log.info("[Seeder] Seeded {} room price overrides for {} new rooms",
                allPrices.size(), seededRooms);
    }

    /**
     * Membangun daftar harga override untuk satu kamar berdasarkan nama kamar
     * (menentukan multiplier) dan harga dasarnya.
     */
    private List<RoomPrice> buildPrices(Room room, String roomName, BigDecimal basePrice) {
        List<RoomPrice> prices = new ArrayList<>();
        int year = NOW.getYear();
        String name = roomName.toLowerCase();
        BigDecimal multiplier;

        if (name.contains("presidential") || name.contains("royal") || name.contains("kempinski")
                || name.contains("ludovico")) {
            multiplier = new BigDecimal("2.5");
        } else if (name.contains("suite") || name.contains("villa")) {
            multiplier = new BigDecimal("2.0");
        } else if (name.contains("executive") || name.contains("club") || name.contains("deluxe")) {
            multiplier = new BigDecimal("1.5");
        } else {
            multiplier = new BigDecimal("1.2");
        }

        // Periode liburan akhir tahun (high season)
        prices.add(RoomPrice.builder()
                .room(room)
                .startDate(LocalDate.of(year, 12, 20))
                .endDate(LocalDate.of(year, 12, 31))
                .pricePerNight(basePrice.multiply(multiplier))
                .status(RoomPriceStatus.ACTIVE)
                .notes("Holiday season surcharge")
                .build());

        // Periode Tahun Baru (peak)
        prices.add(RoomPrice.builder()
                .room(room)
                .startDate(LocalDate.of(year, 12, 30))
                .endDate(LocalDate.of(year, 12, 31))
                .pricePerNight(basePrice.multiply(multiplier.multiply(new BigDecimal("1.5"))))
                .status(RoomPriceStatus.ACTIVE)
                .notes("New Year's Eve premium")
                .build());

        // Periode libur 17 Agustus (weekend Independence Day)
        LocalDate independenceDay = LocalDate.of(year, 8, 17);
        prices.add(RoomPrice.builder()
                .room(room)
                .startDate(independenceDay)
                .endDate(independenceDay)
                .pricePerNight(basePrice.multiply(new BigDecimal("1.3")))
                .status(RoomPriceStatus.ACTIVE)
                .notes("Independence Day weekend")
                .build());

        return prices;
    }
}
