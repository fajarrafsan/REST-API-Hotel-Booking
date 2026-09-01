package com.hotel_service.hotel.seeder;

import java.util.Map;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.hotel_service.hotel.models.Hotel;
import com.hotel_service.hotel.models.HotelImage;
import com.hotel_service.hotel.repository.HotelImageRepository;
import com.hotel_service.hotel.repository.HotelRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Seeds one dependable, locally-served primary image for every demo hotel.
 *
 * <p>The image files live in the frontend's {@code public/images/seed} folder,
 * so development and production builds do not depend on a personal host folder,
 * Cloudinary credentials, or an external hotlink. Existing hotel images are
 * preserved.</p>
 */
@Component
@Order(2)
@RequiredArgsConstructor
@Slf4j
public class HotelImageSeeder implements CommandLineRunner {

    private static final Map<String, String> IMAGE_BY_HOTEL = Map.ofEntries(
            Map.entry("Hotel Mulia Senayan Jakarta", "/images/seed/hotels/mulia.jpg"),
            Map.entry("AYANA Resort Bali", "/images/seed/hotels/ayana.jpg"),
            Map.entry("Hotel Tentrem Yogyakarta", "/images/seed/hotels/tentrem.jpg"),
            Map.entry("JW Marriott Hotel Medan", "/images/seed/hotels/marriott-medan.jpg"),
            Map.entry("The Westin Surabaya", "/images/seed/hotels/westin-surabaya.jpg"),
            Map.entry("The Oberoi Beach Resort Lombok", "/images/seed/hotels/oberoi-lombok.jpg"),
            Map.entry("Plataran Borobudur Resort & Spa", "/images/seed/hotels/plataran-borobudur.jpg"),
            Map.entry("Aston Makassar Hotel & Convention Center", "/images/seed/hotels/aston-makassar.jpg"),
            Map.entry("Hotel Indonesia Kempinski Jakarta", "/images/seed/hotels/kempinski-jakarta.jpg"),
            Map.entry("Maya Ubud Resort & Spa", "/images/seed/hotels/maya-ubud.jpg"),
            Map.entry("Arunika Heritage Bandung", "/images/seed/hotels/arunika-bandung.png"),
            Map.entry("Samudra Nusa Resort Belitung", "/images/seed/hotels/samudra-belitung.png"),
            Map.entry("Mahakam Riverside Hotel Samarinda", "/images/seed/hotels/mahakam-samarinda.png"),
            Map.entry("Tanjung Bunga Hotel Manado", "/images/seed/hotels/tanjung-bunga-manado.png"),
            Map.entry("Pusako Minang Hotel Bukittinggi", "/images/seed/hotels/pusako-bukittinggi.png"),
            Map.entry("Cendana Kupang Seaside Hotel", "/images/seed/hotels/cendana-kupang.png"),
            Map.entry("Ambon Bay Retreat", "/images/seed/hotels/ambon-bay.png"),
            Map.entry("Cenderawasih Jayapura Hotel", "/images/seed/hotels/cenderawasih-jayapura.png"),
            Map.entry("Borneo Equator Hotel Pontianak", "/images/seed/hotels/borneo-pontianak.png"),
            Map.entry("Sriwijaya Riverside Palembang", "/images/seed/hotels/sriwijaya-palembang.png"),
            Map.entry("Krakatau View Hotel Bandar Lampung", "/images/seed/hotels/krakatau-lampung.png"),
            Map.entry("Batam Marina Suites", "/images/seed/hotels/batam-marina.png"),
            Map.entry("Adikara Solo Heritage", "/images/seed/hotels/adikara-solo.png"),
            Map.entry("Malang Highland Resort", "/images/seed/hotels/malang-highland.png"),
            Map.entry("Ijen Banyuwangi Garden Resort", "/images/seed/hotels/ijen-banyuwangi.png"),
            Map.entry("Spice Island Hotel Ternate", "/images/seed/hotels/spice-island-ternate.png"),
            Map.entry("Coral Bay Hotel Kendari", "/images/seed/hotels/coral-bay-kendari.png"),
            Map.entry("Serambi Aceh Grand Hotel", "/images/seed/hotels/serambi-aceh.png"),
            Map.entry("Lancang Kuning Hotel Pekanbaru", "/images/seed/hotels/lancang-kuning-pekanbaru.png"),
            Map.entry("Mandalika Sagara Villas", "/images/seed/hotels/mandalika-sagara.png"));

    private final HotelImageRepository hotelImageRepository;
    private final HotelRepository hotelRepository;

    @Override
    public void run(String... args) {
        int seeded = 0;
        for (Hotel hotel : hotelRepository.findAll()) {
            if (!hotelImageRepository.findByHotelIdOrderByDisplayOrderAsc(hotel.getId()).isEmpty()) {
                continue;
            }

            String imageUrl = IMAGE_BY_HOTEL.get(hotel.getName());
            if (imageUrl == null) {
                continue;
            }

            hotelImageRepository.save(HotelImage.builder()
                    .hotel(hotel)
                    .imageUrl(imageUrl)
                    .publicId(null)
                    .altText("Foto utama " + hotel.getName())
                    .displayOrder(1)
                    .isPrimary(true)
                    .fileHash(null)
                    .build());

            if (hotel.getThumbnailUrl() == null
                    || hotel.getThumbnailUrl().isBlank()
                    || hotel.getThumbnailUrl().contains("images.unsplash.com")) {
                hotel.setThumbnailUrl(imageUrl);
                hotelRepository.save(hotel);
            }
            seeded++;
        }

        log.info("Seeded local primary images for {} hotels", seeded);
    }
}
