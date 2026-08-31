package com.room_service.room.seeder;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import com.room_service.room.model.room.Room;
import com.room_service.room.model.room.RoomStatus;
import com.room_service.room.repository.RoomRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Seeder untuk tabel {@code rooms}.
 *
 * <p>Berjalan pertama kali (@Order 1) setelah tabel dibentuk oleh Flyway.
 * Mengambil daftar hotel dari tabel {@code hotels} (milik hotel-service,
 * database di-share) lalu membuat kamar untuk setiap hotel aktif berdasarkan
 * nama hotel. Hotel demo lama menggunakan katalog khusus, sedangkan hotel baru
 * otomatis memperoleh empat tipe kamar generik.</p>
 *
 * <p>Setiap tipe kamar mewakili satu baris {Room} (bukan unit fisik).
 * View type diisi otomatis dari nama kamar melalui {@link #resolveViewType(String)}.</p>
 */
@Component
@ConditionalOnProperty(name = "app.seeder.enabled", havingValue = "true")
@Order(1)
@RequiredArgsConstructor
@Slf4j
public class RoomSeeder implements CommandLineRunner {
        private final RoomRepository roomRepository;
        private final JdbcTemplate jdbcTemplate;

        /**
         * Entry point seeder: seeder semua room untuk semua hotel yang ada.
         */
        @Override
        public void run(String... args) {
                // Ambil hotel aktif dari tabel shared milik hotel-service. room-service
                // menunggu hotel-service sehat di Docker sehingga HotelSeeder selesai lebih dulu.
                List<Map<String, Object>> hotels = jdbcTemplate.queryForList(
                                "SELECT id, name, star_rating FROM hotels WHERE status = 'ACTIVE' ORDER BY id");

                for (Map<String, Object> hotel : hotels) {
                        Long hotelId = ((Number) hotel.get("id")).longValue();
                        String hotelName = (String) hotel.get("name");
                        int starRating = ((Number) hotel.get("star_rating")).intValue();
                        // Pilih template kamar sesuai nama hotel
                        List<Room> rooms = getRoomsByHotelName(hotelId, hotelName, starRating).stream()
                                        .filter(room -> !roomRepository.existsByHotelIdAndRoomNameIgnoreCaseAndStatusNot(
                                                        hotelId, room.getRoomName(), RoomStatus.DELETED))
                                        .toList();
                        // Isi viewType berdasarkan pola nama kamar
                        rooms.forEach(r -> r.setViewType(resolveViewType(r.getRoomName())));
                        if (!rooms.isEmpty()) {
                                roomRepository.saveAll(rooms);
                        }
                        log.info("Seeded {} rooms for {} (ID: {})", rooms.size(), hotelName, hotelId);
                }

                log.info("Ensured demo room catalog exists for every known hotel");
        }

        List<Room> getRoomsByHotelName(Long hotelId, String hotelName, int starRating) {
                return switch (hotelName) {
                        case "Hotel Mulia Senayan Jakarta" -> muliaRooms(hotelId);
                        case "AYANA Resort Bali" -> ayanaRooms(hotelId);
                        case "Hotel Tentrem Yogyakarta" -> tentremRooms(hotelId);
                        case "JW Marriott Hotel Medan" -> marriottRooms(hotelId);
                        case "The Westin Surabaya" -> westinRooms(hotelId);
                        case "The Oberoi Beach Resort Lombok" -> oberoiRooms(hotelId);
                        case "Plataran Borobudur Resort & Spa" -> plataranRooms(hotelId);
                        case "Aston Makassar Hotel & Convention Center" -> astonRooms(hotelId);
                        case "Hotel Indonesia Kempinski Jakarta" -> kempinskiRooms(hotelId);
                        case "Maya Ubud Resort & Spa" -> mayaRooms(hotelId);
                        default -> genericRooms(hotelId, hotelName, starRating);
                };
        }

        /**
         * Katalog fallback untuk hotel yang tidak mempunyai template khusus.
         * Nama tipe sengaja memakai tipe yang juga dikenali RoomUnitSeeder dan
         * RoomImageSeeder. Harga diturunkan secara deterministik dari bintang
         * hotel, bukan dari ID hotel, sehingga hasil seed stabil di semua mesin.
         */
        private List<Room> genericRooms(Long hotelId, String hotelName, int starRating) {
                int normalizedStars = Math.max(1, Math.min(5, starRating));
                BigDecimal standardPrice = BigDecimal.valueOf(400_000L + (normalizedStars * 200_000L));

                return List.of(
                                Room.builder()
                                                .hotelId(hotelId).roomName("Standard Room")
                                                .description("Kamar nyaman di " + hotelName
                                                                + " dengan fasilitas esensial untuk perjalanan bisnis maupun liburan")
                                                .basePrice(standardPrice)
                                                .capacityAdult(2).capacityChild(1).maxOccupancy(3).totalBeds(1)
                                                .roomSize(28.0 + normalizedStars).roomSizeUnit("sqm")
                                                .status(RoomStatus.ACTIVE).build(),
                                Room.builder()
                                                .hotelId(hotelId).roomName("Deluxe Room")
                                                .description("Kamar deluxe luas di " + hotelName
                                                                + " dengan area duduk dan pemandangan sekitar hotel")
                                                .basePrice(standardPrice.multiply(new BigDecimal("1.45")))
                                                .capacityAdult(2).capacityChild(1).maxOccupancy(3).totalBeds(2)
                                                .roomSize(34.0 + normalizedStars).roomSizeUnit("sqm")
                                                .status(RoomStatus.ACTIVE).build(),
                                Room.builder()
                                                .hotelId(hotelId).roomName("Executive Room")
                                                .description("Kamar executive di " + hotelName
                                                                + " dengan ruang kerja dan fasilitas premium")
                                                .basePrice(standardPrice.multiply(new BigDecimal("2.00")))
                                                .capacityAdult(2).capacityChild(1).maxOccupancy(3).totalBeds(2)
                                                .roomSize(40.0 + normalizedStars).roomSizeUnit("sqm")
                                                .status(RoomStatus.ACTIVE).build(),
                                Room.builder()
                                                .hotelId(hotelId).roomName("Family Suite")
                                                .description("Suite keluarga di " + hotelName
                                                                + " dengan ruang tamu terpisah untuk pengalaman menginap yang lapang")
                                                .basePrice(standardPrice.multiply(new BigDecimal("2.80")))
                                                .capacityAdult(4).capacityChild(2).maxOccupancy(6).totalBeds(3)
                                                .roomSize(60.0 + (normalizedStars * 2.0)).roomSizeUnit("sqm")
                                                .status(RoomStatus.ACTIVE).build());
        }

        // ==================== HOTEL MULIA SENAYAN ====================
        private List<Room> muliaRooms(Long hotelId) {
                List<Room> rooms = new ArrayList<>();
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Standard Room")
                                .description("Kamar standar mewah dengan pemandangan kota")
                                .basePrice(new BigDecimal("2500000"))
                                .capacityAdult(2).capacityChild(1).maxOccupancy(3).totalBeds(2)
                                .roomSize(35.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Deluxe Room")
                                .description("Kamar deluxe dengan area duduk dan pemandangan taman")
                                .basePrice(new BigDecimal("3500000"))
                                .capacityAdult(2).capacityChild(1).maxOccupancy(3).totalBeds(2)
                                .roomSize(42.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Executive Room")
                                .description("Kamar executive dengan akses executive lounge dan fasilitas premium")
                                .basePrice(new BigDecimal("5000000"))
                                .capacityAdult(2).capacityChild(1).maxOccupancy(3).totalBeds(2)
                                .roomSize(48.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Junior Suite")
                                .description("Suite mewah dengan ruang tamu terpisah dan pemandangan Lapangan Golf Senayan")
                                .basePrice(new BigDecimal("7500000"))
                                .capacityAdult(2).capacityChild(2).maxOccupancy(4).totalBeds(2)
                                .roomSize(65.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Executive Suite")
                                .description("Suite executive dengan ruang tamu luas, ruang kerja, dan pemandangan kota")
                                .basePrice(new BigDecimal("12000000"))
                                .capacityAdult(3).capacityChild(2).maxOccupancy(5).totalBeds(3)
                                .roomSize(90.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Presidential Suite")
                                .description("Suite presiden termewah dengan ruangan privat, ruang makan, dan butler service")
                                .basePrice(new BigDecimal("35000000"))
                                .capacityAdult(4).capacityChild(2).maxOccupancy(6).totalBeds(4)
                                .roomSize(180.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                return rooms;
        }

        // ==================== AYANA RESORT BALI ====================
        private List<Room> ayanaRooms(Long hotelId) {
                List<Room> rooms = new ArrayList<>();
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Garden View Room")
                                .description("Kamar dengan pemandangan taman tropis yang asri")
                                .basePrice(new BigDecimal("3000000"))
                                .capacityAdult(2).capacityChild(1).maxOccupancy(3).totalBeds(2)
                                .roomSize(40.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Ocean View Room")
                                .description("Kamar dengan pemandangan langsung ke Teluk Jimbaran")
                                .basePrice(new BigDecimal("4500000"))
                                .capacityAdult(2).capacityChild(1).maxOccupancy(3).totalBeds(2)
                                .roomSize(42.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Ocean Front Room")
                                .description("Kamar menghadap laut langsung dengan balkon pribadi")
                                .basePrice(new BigDecimal("6000000"))
                                .capacityAdult(2).capacityChild(1).maxOccupancy(3).totalBeds(2)
                                .roomSize(45.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Club Room")
                                .description("Kamar premium dengan akses AYANA Club Exclusive lounge")
                                .basePrice(new BigDecimal("7500000"))
                                .capacityAdult(2).capacityChild(1).maxOccupancy(3).totalBeds(2)
                                .roomSize(48.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Ocean Suite")
                                .description("Suite mewah dengan ruang tamu, pemandangan laut, dan akses Rock Bar VIP")
                                .basePrice(new BigDecimal("15000000"))
                                .capacityAdult(3).capacityChild(2).maxOccupancy(5).totalBeds(3)
                                .roomSize(85.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Cliff Cottage")
                                .description("Vila pribadi di atas tebing dengan kolam renang infinity dan pemandangan laut")
                                .basePrice(new BigDecimal("35000000"))
                                .capacityAdult(4).capacityChild(2).maxOccupancy(6).totalBeds(3)
                                .roomSize(150.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                return rooms;
        }

        // ==================== HOTEL TENTREM YOGYAKARTA ====================
        private List<Room> tentremRooms(Long hotelId) {
                List<Room> rooms = new ArrayList<>();
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Tentrem Room")
                                .description("Kamar dengan nuansa Jawa klasik dan perabotan kayu jati")
                                .basePrice(new BigDecimal("2200000"))
                                .capacityAdult(2).capacityChild(1).maxOccupancy(3).totalBeds(2)
                                .roomSize(38.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Deluxe Tentrem")
                                .description("Kamar deluxe dengan bathtub dan pemandangan taman tropis")
                                .basePrice(new BigDecimal("3200000"))
                                .capacityAdult(2).capacityChild(1).maxOccupancy(3).totalBeds(2)
                                .roomSize(45.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Tentrem Suite")
                                .description("Suite dengan ruang tamu terpisah, ornamen seni Jawa, dan pemandangan kolam renang")
                                .basePrice(new BigDecimal("5500000"))
                                .capacityAdult(2).capacityChild(2).maxOccupancy(4).totalBeds(2)
                                .roomSize(70.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Prawira Suite")
                                .description("Suite premium dengan ruang kerja privat, ruang makan, dan layanan butler")
                                .basePrice(new BigDecimal("9000000"))
                                .capacityAdult(3).capacityChild(2).maxOccupancy(5).totalBeds(3)
                                .roomSize(95.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Prambanan Suite")
                                .description("Suite termewah dengan pemandangan Candi Prambanan, ruang privat mewah, dan infinity pool")
                                .basePrice(new BigDecimal("18000000"))
                                .capacityAdult(4).capacityChild(2).maxOccupancy(6).totalBeds(4)
                                .roomSize(140.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                return rooms;
        }

        // ==================== JW MARRIOTT MEDAN ====================
        private List<Room> marriottRooms(Long hotelId) {
                List<Room> rooms = new ArrayList<>();
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Standard Room")
                                .description("Kamar standar elegan dengan fasilitas modern")
                                .basePrice(new BigDecimal("1800000"))
                                .capacityAdult(2).capacityChild(1).maxOccupancy(3).totalBeds(2)
                                .roomSize(32.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Deluxe Room")
                                .description("Kamar deluxe dengan pemandangan cakrawala kota Medan")
                                .basePrice(new BigDecimal("2500000"))
                                .capacityAdult(2).capacityChild(1).maxOccupancy(3).totalBeds(2)
                                .roomSize(38.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Executive Room")
                                .description("Kamar executive dengan akses lounge dan fasilitas bisnis")
                                .basePrice(new BigDecimal("3500000"))
                                .capacityAdult(2).capacityChild(1).maxOccupancy(3).totalBeds(2)
                                .roomSize(42.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Club Room")
                                .description("Kamar premium dengan akses JW Club, sarapan eksklusif, dan cocktails evening")
                                .basePrice(new BigDecimal("4500000"))
                                .capacityAdult(2).capacityChild(1).maxOccupancy(3).totalBeds(2)
                                .roomSize(45.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Junior Suite")
                                .description("Suite dengan ruang tamu terpisah dan pemandangan kota")
                                .basePrice(new BigDecimal("6500000"))
                                .capacityAdult(2).capacityChild(2).maxOccupancy(4).totalBeds(2)
                                .roomSize(65.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Executive Suite")
                                .description("Suite executive mewah dengan ruang kerja dan ruang makan pribadi")
                                .basePrice(new BigDecimal("10000000"))
                                .capacityAdult(3).capacityChild(2).maxOccupancy(5).totalBeds(3)
                                .roomSize(85.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                return rooms;
        }

        // ==================== THE WESTIN SURABAYA ====================
        private List<Room> westinRooms(Long hotelId) {
                List<Room> rooms = new ArrayList<>();
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Standard Room")
                                .description("Kamar standar dengan Heavenly Bed yang ikonik dan pemandangan kota")
                                .basePrice(new BigDecimal("2000000"))
                                .capacityAdult(2).capacityChild(1).maxOccupancy(3).totalBeds(2)
                                .roomSize(33.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Deluxe Room")
                                .description("Kamar deluxe dengan pemandangan 360 derajat kota Surabaya dari Pakuwon Mall")
                                .basePrice(new BigDecimal("2800000"))
                                .capacityAdult(2).capacityChild(1).maxOccupancy(3).totalBeds(2)
                                .roomSize(38.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Executive Room")
                                .description("Kamar executive dengan akses Westin Executive Club Lounge")
                                .basePrice(new BigDecimal("4000000"))
                                .capacityAdult(2).capacityChild(1).maxOccupancy(3).totalBeds(2)
                                .roomSize(43.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Club Room")
                                .description("Kamar premium dengan layanan concierge pribadi dan fasilitas exclusive")
                                .basePrice(new BigDecimal("5000000"))
                                .capacityAdult(2).capacityChild(1).maxOccupancy(3).totalBeds(2)
                                .roomSize(45.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Junior Suite")
                                .description("Suite dengan ruang tamu, Heavenly Bed, dan pemandangan kota")
                                .basePrice(new BigDecimal("7000000"))
                                .capacityAdult(2).capacityChild(2).maxOccupancy(4).totalBeds(2)
                                .roomSize(62.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Westin Suite")
                                .description("Suite termewah dengan ruang tamu luas, ruang makan, dan pemandangan kota panoramic")
                                .basePrice(new BigDecimal("15000000"))
                                .capacityAdult(3).capacityChild(2).maxOccupancy(5).totalBeds(3)
                                .roomSize(95.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                return rooms;
        }

        // ==================== THE OBEROI LOMBOK ====================
        private List<Room> oberoiRooms(Long hotelId) {
                List<Room> rooms = new ArrayList<>();
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Garden Villa")
                                .description("Vila pribadi dengan taman tropis dan akses kolam renang")
                                .basePrice(new BigDecimal("5000000"))
                                .capacityAdult(2).capacityChild(1).maxOccupancy(3).totalBeds(2)
                                .roomSize(80.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Ocean Villa")
                                .description("Vila menghadap laut dengan terras pribadi dan pemandangan Gunung Rinjani")
                                .basePrice(new BigDecimal("8000000"))
                                .capacityAdult(2).capacityChild(1).maxOccupancy(3).totalBeds(2)
                                .roomSize(100.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Pool Villa")
                                .description("Vila dengan kolam renang pribadi, taman tropis, dan pemandangan laut")
                                .basePrice(new BigDecimal("12000000"))
                                .capacityAdult(2).capacityChild(2).maxOccupancy(4).totalBeds(2)
                                .roomSize(120.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Beach Villa")
                                .description("Vila tepi pantai dengan akses langsung ke Pantai Medana dan sunset view")
                                .basePrice(new BigDecimal("18000000"))
                                .capacityAdult(3).capacityChild(2).maxOccupancy(5).totalBeds(3)
                                .roomSize(140.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Royal Villa")
                                .description("Vila termewah dengan ruang tamu, ruang makan privat, kolam renang, dan butler service")
                                .basePrice(new BigDecimal("35000000"))
                                .capacityAdult(4).capacityChild(2).maxOccupancy(6).totalBeds(4)
                                .roomSize(200.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Sunset Villa")
                                .description("Vila premium dengan pemandangan sunset terbaik, private pool, dan rooftop terrace")
                                .basePrice(new BigDecimal("25000000"))
                                .capacityAdult(3).capacityChild(2).maxOccupancy(5).totalBeds(3)
                                .roomSize(160.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                return rooms;
        }

        // ==================== PLATARAN BOROBUDUR ====================
        private List<Room> plataranRooms(Long hotelId) {
                List<Room> rooms = new ArrayList<>();
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Garden Suite")
                                .description("Suite gaya Jawa klasik dengan taman pribadi dan pemandangan perbukitan Menoreh")
                                .basePrice(new BigDecimal("3500000"))
                                .capacityAdult(2).capacityChild(1).maxOccupancy(3).totalBeds(2)
                                .roomSize(55.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Borobudur Suite")
                                .description("Suite dengan pemandangan langsung ke Candi Borobudur dan terras sunrise")
                                .basePrice(new BigDecimal("6000000"))
                                .capacityAdult(2).capacityChild(2).maxOccupancy(4).totalBeds(2)
                                .roomSize(65.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Family Suite")
                                .description("Suite keluarga dengan 2 kamar tidur, ruang bermain anak, dan pemandangan alam")
                                .basePrice(new BigDecimal("7500000"))
                                .capacityAdult(4).capacityChild(3).maxOccupancy(7).totalBeds(4)
                                .roomSize(85.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Plataran Suite")
                                .description("Suite premium dengan ruang tamu luas, ruang makan, dan pemandangan lembah")
                                .basePrice(new BigDecimal("12000000"))
                                .capacityAdult(3).capacityChild(2).maxOccupancy(5).totalBeds(3)
                                .roomSize(100.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Cetho Suite")
                                .description("Suite mewah bernuansa tradisional Jawa dengan perabotan antik dan pemandangan candi")
                                .basePrice(new BigDecimal("15000000"))
                                .capacityAdult(3).capacityChild(2).maxOccupancy(5).totalBeds(3)
                                .roomSize(110.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Panataran Suite")
                                .description(
                                                "Suite termewah dengan private pool, taman pribadi, dan pemandangan 360 derajat perbukitan")
                                .basePrice(new BigDecimal("25000000"))
                                .capacityAdult(4).capacityChild(2).maxOccupancy(6).totalBeds(4)
                                .roomSize(150.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                return rooms;
        }

        // ==================== ASTON MAKASSAR ====================
        private List<Room> astonRooms(Long hotelId) {
                List<Room> rooms = new ArrayList<>();
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Standard Room")
                                .description("Kamar standar nyaman dengan fasilitas lengkap dan dekat Pantai Losari")
                                .basePrice(new BigDecimal("800000"))
                                .capacityAdult(2).capacityChild(1).maxOccupancy(3).totalBeds(2)
                                .roomSize(28.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Deluxe Room")
                                .description("Kamar deluxe dengan pemandangan kota Makassar dan fasilitas premium")
                                .basePrice(new BigDecimal("1200000"))
                                .capacityAdult(2).capacityChild(1).maxOccupancy(3).totalBeds(2)
                                .roomSize(33.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Superior Room")
                                .description("Kamar superior dengan pemandangan laut dan area duduk")
                                .basePrice(new BigDecimal("1500000"))
                                .capacityAdult(2).capacityChild(1).maxOccupancy(3).totalBeds(2)
                                .roomSize(36.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Junior Suite")
                                .description("Suite dengan ruang tamu, pemandangan laut, dan akses rooftop pool")
                                .basePrice(new BigDecimal("2500000"))
                                .capacityAdult(2).capacityChild(2).maxOccupancy(4).totalBeds(2)
                                .roomSize(50.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Executive Suite")
                                .description("Suite executive dengan ruang kerja, ruang makan, dan pemandangan panoramic")
                                .basePrice(new BigDecimal("4000000"))
                                .capacityAdult(3).capacityChild(2).maxOccupancy(5).totalBeds(3)
                                .roomSize(65.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Convention Suite")
                                .description("Suite terluas dengan ruang pertemuan privat dan fasilitas konvensi")
                                .basePrice(new BigDecimal("6000000"))
                                .capacityAdult(4).capacityChild(2).maxOccupancy(6).totalBeds(4)
                                .roomSize(80.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                return rooms;
        }

        // ==================== HOTEL INDONESIA KEMPINSKI ====================
        private List<Room> kempinskiRooms(Long hotelId) {
                List<Room> rooms = new ArrayList<>();
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Deluxe Room")
                                .description("Kamar deluxe dengan pemandangan Bundaran HI dan interior bergaya Eropa")
                                .basePrice(new BigDecimal("3000000"))
                                .capacityAdult(2).capacityChild(1).maxOccupancy(3).totalBeds(2)
                                .roomSize(36.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Premier Room")
                                .description("Kamar premier dengan pemandangan Thamrin dan fasilitas premium")
                                .basePrice(new BigDecimal("4000000"))
                                .capacityAdult(2).capacityChild(1).maxOccupancy(3).totalBeds(2)
                                .roomSize(40.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Grand Deluxe Room")
                                .description("Kamar grand deluxe dengan ruang duduk dan pemandangan pusat kota")
                                .basePrice(new BigDecimal("5500000"))
                                .capacityAdult(2).capacityChild(1).maxOccupancy(3).totalBeds(2)
                                .roomSize(48.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Club Room")
                                .description("Kamar premium dengan akses Kempinski Club, sarapan private, dan evening cocktails")
                                .basePrice(new BigDecimal("7000000"))
                                .capacityAdult(2).capacityChild(1).maxOccupancy(3).totalBeds(2)
                                .roomSize(50.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Kempinski Suite")
                                .description("Suite mewah dengan ruang tamu, ruang makan, dan pemandangan ikonik Bundaran HI")
                                .basePrice(new BigDecimal("15000000"))
                                .capacityAdult(3).capacityChild(2).maxOccupancy(5).totalBeds(3)
                                .roomSize(90.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Presidential Suite")
                                .description(
                                                "Suite presiden termewah dengan ruangan privat, ruang makan 12 orang, piano grand, dan butler 24 jam")
                                .basePrice(new BigDecimal("45000000"))
                                .capacityAdult(4).capacityChild(2).maxOccupancy(6).totalBeds(4)
                                .roomSize(200.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                return rooms;
        }

        // ==================== MAYA UBUD ====================
        private List<Room> mayaRooms(Long hotelId) {
                List<Room> rooms = new ArrayList<>();
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Valley Room")
                                .description("Kamar dengan pemandangan Lembah Sungai Petanu dan taman tropis")
                                .basePrice(new BigDecimal("3500000"))
                                .capacityAdult(2).capacityChild(1).maxOccupancy(3).totalBeds(2)
                                .roomSize(45.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Pool Villa")
                                .description("Vila pribadi dengan kolam renang, taman tropis, dan pemandangan lembah")
                                .basePrice(new BigDecimal("8000000"))
                                .capacityAdult(2).capacityChild(2).maxOccupancy(4).totalBeds(2)
                                .roomSize(100.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("River Villa")
                                .description("Vila tepi sungai dengan terras privat, outdoor shower, dan pemandangan alam")
                                .basePrice(new BigDecimal("12000000"))
                                .capacityAdult(2).capacityChild(2).maxOccupancy(4).totalBeds(2)
                                .roomSize(120.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Maya Suite")
                                .description("Suite premium dengan ruang tamu, ruang makan, dan pemandangan sawah berundak")
                                .basePrice(new BigDecimal("18000000"))
                                .capacityAdult(3).capacityChild(2).maxOccupancy(5).totalBeds(3)
                                .roomSize(140.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Plantation Suite")
                                .description("Suite mewah dengan interior kayu jati antik, private pool, dan pemandangan hutan tropis")
                                .basePrice(new BigDecimal("22000000"))
                                .capacityAdult(3).capacityChild(2).maxOccupancy(5).totalBeds(3)
                                .roomSize(150.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                rooms.add(Room.builder()
                                .hotelId(hotelId).roomName("Ludovico Suite")
                                .description(
                                                "Suite termewah dengan 2 kamar tidur, infinity pool, taman pribadi, dan pemandangan 360 derajat lembah")
                                .basePrice(new BigDecimal("35000000"))
                                .capacityAdult(4).capacityChild(3).maxOccupancy(7).totalBeds(4)
                                .roomSize(200.0).roomSizeUnit("sqm")
                                
                                .status(RoomStatus.ACTIVE).build());
                return rooms;
        }

        /**
         * Menentukan view type sebuah kamar berdasarkan pola nama kamar.
         * Mengembalikan {@code null} jika tidak ada kecocokan (view tidak wajib diisi).
         */
        private String resolveViewType(String roomName) {
                String name = roomName.toLowerCase();
                if (name.contains("ocean") || name.contains("beach") || name.contains("sea")) {
                        return "Ocean View";
                }
                if (name.contains("garden") || name.contains("valley") || name.contains("river")) {
                        return "Garden View";
                }
                if (name.contains("pool")) {
                        return "Pool View";
                }
                if (name.contains("city") || name.contains("convention")) {
                        return "City View";
                }
                if (name.contains("borobudur") || name.contains("prambanan") || name.contains("temple")) {
                        return "Temple View";
                }
                return null;
        }
}
