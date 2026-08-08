package com.hotel_service.hotel.seeder;

import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.hotel_service.hotel.models.Facility;
import com.hotel_service.hotel.models.FacilityCategory;
import com.hotel_service.hotel.models.FacilityStatus;
import com.hotel_service.hotel.repository.FacilityRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@Order(3)
@RequiredArgsConstructor
@Slf4j
public class FacilitySeeder implements CommandLineRunner{
    private final FacilityRepository facilityRepository;

    @Override
    public void run(String... args) {
        if (facilityRepository.count() > 0) {
            return;
        }

        List<Facility> facilities = List.of(
            Facility.builder()
                .name("Lobby Lounge")
                .icon("lobby")
                .category(FacilityCategory.GENERAL)
                .description("Area lobi yang luas dan nyaman untuk tamu")
                .status(FacilityStatus.ACTIVE)
                .build(),

            Facility.builder()
                .name("Concierge")
                .icon("concierge")
                .category(FacilityCategory.GENERAL)
                .description("Layanan pemesanan tiket, tur, dan transportasi")
                .status(FacilityStatus.ACTIVE)
                .build(),

            Facility.builder()
                .name("24-Hour Front Desk")
                .icon("front-desk")
                .category(FacilityCategory.GENERAL)
                .description("Resepsionis melayani 24 jam")
                .status(FacilityStatus.ACTIVE)
                .build(),

            // === INTERNET ===
            Facility.builder()
                .name("Free Wi-Fi")
                .icon("wifi")
                .category(FacilityCategory.INTERNET)
                .description("Akses internet gratis di seluruh area hotel")
                .status(FacilityStatus.ACTIVE)
                .build(),

            Facility.builder()
                .name("Business Center")
                .icon("business-center")
                .category(FacilityCategory.INTERNET)
                .description("Fasilitas komputer dan cetak untuk tamu")
                .status(FacilityStatus.ACTIVE)
                .build(),

            // === FOOD ===
            Facility.builder()
                .name("Breakfast Buffet")
                .icon("breakfast")
                .category(FacilityCategory.FOOD)
                .description("Sarapan prasmanan internasional setiap pagi")
                .status(FacilityStatus.ACTIVE)
                .build(),

            Facility.builder()
                .name("Room Service")
                .icon("room-service")
                .category(FacilityCategory.FOOD)
                .description("Layanan pesan makan ke kamar 24 jam")
                .status(FacilityStatus.ACTIVE)
                .build(),

            Facility.builder()
                .name("Minibar")
                .icon("minibar")
                .category(FacilityCategory.FOOD)
                .description("Kulkas mini dengan aneka minuman dan snack di kamar")
                .status(FacilityStatus.ACTIVE)
                .build(),

            // === FITNESS ===
            Facility.builder()
                .name("Gym / Fitness Center")
                .icon("gym")
                .category(FacilityCategory.FITNESS)
                .description("Ruang gym dengan peralatan lengkap")
                .status(FacilityStatus.ACTIVE)
                .build(),

            Facility.builder()
                .name("Yoga Studio")
                .icon("yoga")
                .category(FacilityCategory.FITNESS)
                .description("Studio yoga untuk sesi pagi dan sore")
                .status(FacilityStatus.ACTIVE)
                .build(),

            // === WELLNESS ===
            Facility.builder()
                .name("Spa")
                .icon("spa")
                .category(FacilityCategory.WELLNESS)
                .description("Layanan pijat dan perawatan tubuh")
                .status(FacilityStatus.ACTIVE)
                .build(),

            Facility.builder()
                .name("Sauna")
                .icon("sauna")
                .category(FacilityCategory.WELLNESS)
                .description("Ruang sauna untuk relaksasi")
                .status(FacilityStatus.ACTIVE)
                .build(),

            Facility.builder()
                .name("Steam Room")
                .icon("steam")
                .category(FacilityCategory.WELLNESS)
                .description("Ruang uap untuk terapi kesehatan")
                .status(FacilityStatus.ACTIVE)
                .build(),

            // === RECREATION ===
            Facility.builder()
                .name("Swimming Pool")
                .icon("pool")
                .category(FacilityCategory.RECREATION)
                .description("Kolam renang outdoor/indoor")
                .status(FacilityStatus.ACTIVE)
                .build(),

            Facility.builder()
                .name("Kids Pool")
                .icon("kids-pool")
                .category(FacilityCategory.RECREATION)
                .description("Kolam renang khusus anak-anak")
                .status(FacilityStatus.ACTIVE)
                .build(),

            Facility.builder()
                .name("Tennis Court")
                .icon("tennis")
                .category(FacilityCategory.RECREATION)
                .description("Lapangan tenis")
                .status(FacilityStatus.ACTIVE)
                .build(),

            Facility.builder()
                .name("Golf Course")
                .icon("golf")
                .category(FacilityCategory.RECREATION)
                .description("Lapangan golf dekat hotel")
                .status(FacilityStatus.ACTIVE)
                .build(),

            Facility.builder()
                .name("Beach Access")
                .icon("beach")
                .category(FacilityCategory.RECREATION)
                .description("Akses langsung ke pantai")
                .status(FacilityStatus.ACTIVE)
                .build(),

            // === BUSINESS ===
            Facility.builder()
                .name("Meeting Room")
                .icon("meeting")
                .category(FacilityCategory.BUSINESS)
                .description("Ruang rapat untuk pertemuan bisnis")
                .status(FacilityStatus.ACTIVE)
                .build(),

            Facility.builder()
                .name("Ballroom")
                .icon("ballroom")
                .category(FacilityCategory.BUSINESS)
                .description("Aula besar untuk acara dan pernikahan")
                .status(FacilityStatus.ACTIVE)
                .build(),

            // === TRANSPORTATION ===
            Facility.builder()
                .name("Airport Shuttle")
                .icon("shuttle")
                .category(FacilityCategory.TRANSPORTATION)
                .description("Layanan antar-jemput bandara")
                .status(FacilityStatus.ACTIVE)
                .build(),

            Facility.builder()
                .name("Valet Parking")
                .icon("parking")
                .category(FacilityCategory.TRANSPORTATION)
                .description("Layanan parkir oleh petugas")
                .status(FacilityStatus.ACTIVE)
                .build(),

            // === ACCESSIBILITY ===
            Facility.builder()
                .name("Wheelchair Accessible")
                .icon("wheelchair")
                .category(FacilityCategory.ACCESSIBILITY)
                .description("Akses kursi roda di seluruh area")
                .status(FacilityStatus.ACTIVE)
                .build(),

            // === FAMILY ===
            Facility.builder()
                .name("Kids Club")
                .icon("kids-club")
                .category(FacilityCategory.FAMILY)
                .description("Area bermain dan aktivitas untuk anak-anak")
                .status(FacilityStatus.ACTIVE)
                .build(),

            Facility.builder()
                .name("Babysitting Service")
                .icon("babysitter")
                .category(FacilityCategory.FAMILY)
                .description("Layanan penitipan anak")
                .status(FacilityStatus.ACTIVE)
                .build(),

            // === SECURITY ===
            Facility.builder()
                .name("24-Hour Security")
                .icon("security")
                .category(FacilityCategory.SECURITY)
                .description("Keamanan 24 jam dengan CCTV")
                .status(FacilityStatus.ACTIVE)
                .build(),

            Facility.builder()
                .name("In-Room Safe")
                .icon("safe")
                .category(FacilityCategory.SECURITY)
                .description("Brankas aman di dalam kamar")
                .status(FacilityStatus.ACTIVE)
                .build(),

            // === DINING ===
            Facility.builder()
                .name("Restaurant")
                .icon("restaurant")
                .category(FacilityCategory.DINING)
                .description("Restoran dengan menu internasional dan lokal")
                .status(FacilityStatus.ACTIVE)
                .build(),

            Facility.builder()
                .name("Bar & Lounge")
                .icon("bar")
                .category(FacilityCategory.DINING)
                .description("Bar dengan pilihan koktail dan minuman")
                .status(FacilityStatus.ACTIVE)
                .build(),

            Facility.builder()
                .name("Rooftop Dining")
                .icon("rooftop")
                .category(FacilityCategory.DINING)
                .description("Restoran di atap dengan pemandangan kota")
                .status(FacilityStatus.ACTIVE)
                .build()
        );

        facilityRepository.saveAll(facilities);
        log.info("Seeded {} facilities", facilities.size());
    }
}
