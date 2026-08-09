package com.hotel_service.hotel.seeder;

import java.time.LocalTime;
import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.hotel_service.hotel.models.Hotel;
import com.hotel_service.hotel.models.HotelStatus;
import com.hotel_service.hotel.models.PropertyType;
import com.hotel_service.hotel.repository.HotelRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@Order(1)
@RequiredArgsConstructor
@Slf4j
public class HotelSeeder implements CommandLineRunner {

    private final HotelRepository hotelRepository;

    @Override
    public void run(String... args) {
        if (hotelRepository.count() > 0) {
            return;
        }

        List<Hotel> hotels = List.of(
            Hotel.builder()
                .name("Hotel Mulia Senayan Jakarta")
                .description("Hotel mewah bintang 5 yang terletak di jantung kota Jakarta, menawarkan pemandangan Lapangan Golf Senayan, restoran berkelas internasional, serta layanan kemewahan terbaik bagi para pelaku bisnis dan wisatawan.")
                .starRating(5)
                .phone("+62215747777")
                .email("info.jakarta@hotelmulia.com")
                .website("https://themulia.com/jakarta")
                .country("Indonesia")
                .province("DKI Jakarta")
                .city("Jakarta Pusat")
                .district("Tanah Abang")
                .postalCode("10270")
                .address("Jl. Asia Afrika, Gelora")
                .latitude(-6.2163)
                .longitude(106.7978)
                .checkInTime(LocalTime.of(15, 0))
                .checkOutTime(LocalTime.of(12, 0))
                .thumbnailUrl("https://images.unsplash.com/photo-1566073771259-6a8506099945")
                .propertyType(PropertyType.HOTEL)
                .status(HotelStatus.ACTIVE)
                .build(),

            Hotel.builder()
                .name("AYANA Resort Bali")
                .description("Resort mewah yang terletak di atas tebing teluk Jimbaran dengan pemandangan matahari terbenam yang ikonik, menawarkan akses ke Rock Bar yang terkenal, pantai pribadi, dan berbagai kolam renang kelas dunia.")
                .starRating(5)
                .phone("+62361702222")
                .email("reservation@ayanaresort.com")
                .website("https://www.ayana.com/bali/ayana-resort-and-spa")
                .country("Indonesia")
                .province("Bali")
                .city("Badung")
                .district("Kuta Selatan")
                .postalCode("80364")
                .address("Jl. Karang Mas Sejahtera, Jimbaran")
                .latitude(-8.7863)
                .longitude(115.1378)
                .checkInTime(LocalTime.of(15, 0))
                .checkOutTime(LocalTime.of(12, 0))
                .thumbnailUrl("https://images.unsplash.com/photo-1582719508461-905c673771fd")
                .propertyType(PropertyType.HOTEL)
                .status(HotelStatus.ACTIVE)
                .build(),

            Hotel.builder()
                .name("Hotel Tentrem Yogyakarta")
                .description("Mengusung nuansa kebudayaan Jawa yang kental namun modern, Hotel Tentrem menawarkan suasana damai dan tenteram dengan kolam renang bernuansa tropis, fasilitas spa mewah, serta pelayanan yang sangat hangat.")
                .starRating(5)
                .phone("+622746415555")
                .email("info.yogyakarta@hoteltentrem.com")
                .website("https://yogyakarta.hoteltentrem.com")
                .country("Indonesia")
                .province("DI Yogyakarta")
                .city("Yogyakarta")
                .district("Jetis")
                .postalCode("55233")
                .address("Jl. P. Mangkubumi No. 72A, Cokrodiningratan")
                .latitude(-7.7797)
                .longitude(110.3672)
                .checkInTime(LocalTime.of(15, 0))
                .checkOutTime(LocalTime.of(12, 0))
                .thumbnailUrl("https://images.unsplash.com/photo-1542314831-068cd1dbfeeb")
                .propertyType(PropertyType.HOTEL)
                .status(HotelStatus.ACTIVE)
                .build(),

            Hotel.builder()
                .name("JW Marriott Hotel Medan")
                .description("Terletak strategis di pusat kota Medan, hotel bintang 5 ini menawarkan kamar-kamar elegan dengan pemandangan cakrawala kota, kolam renang infinity outdoor, serta akses mudah ke berbagai tempat bersejarah.")
                .starRating(5)
                .phone("+62614553333")
                .email("res.jwmedan@marriott.com")
                .website("https://www.marriott.com/en-us/hotels/mesmd-jw-marriott-hotel-medan")
                .country("Indonesia")
                .province("Sumatera Utara")
                .city("Medan")
                .district("Medan Barat")
                .postalCode("20111")
                .address("Jl. Putri Hijau No. 10, Kesawan")
                .latitude(3.5976)
                .longitude(98.6749)
                .checkInTime(LocalTime.of(15, 0))
                .checkOutTime(LocalTime.of(12, 0))
                .thumbnailUrl("https://images.unsplash.com/photo-1571896349842-33c89424de2d")
                .propertyType(PropertyType.HOTEL)
                .status(HotelStatus.ACTIVE)
                .build(),

            Hotel.builder()
                .name("The Westin Surabaya")
                .description("Berada di atas Pakuwon Mall Surabaya Barat, hotel mewah ini menghadirkan kamar modern dengan pemandangan kota 360 derajat, Heavenly Bed yang ikonik, serta fasilitas kebugaran premium untuk pengalaman menginap tak terlupakan.")
                .starRating(5)
                .phone("+623151232888")
                .email("westin.surabaya@westin.com")
                .website("https://www.marriott.com/en-us/hotels/subwi-the-westin-surabaya")
                .country("Indonesia")
                .province("Jawa Timur")
                .city("Surabaya")
                .district("Wiyung")
                .postalCode("60216")
                .address("Pakuwon Mall, Jl. Puncak Indah Lontar No. 2")
                .latitude(-7.2891)
                .longitude(112.6754)
                .checkInTime(LocalTime.of(15, 0))
                .checkOutTime(LocalTime.of(12, 0))
                .thumbnailUrl("https://images.unsplash.com/photo-1520250497591-112f2f40a3f4")
                .propertyType(PropertyType.APARTMENT)
                .status(HotelStatus.ACTIVE)
                .build(),

            Hotel.builder()
                .name("The Oberoi Beach Resort Lombok")
                .description("Resort eksklusif di tepi Pantai Medana yang tenang dengan pemandangan Gunung Rinjani dan Kepulauan Gili, menawarkan vila-vila pribadi berkubah tradisional dengan taman tropis dan akses pantai langsung.")
                .starRating(5)
                .phone("+62370638444")
                .email("reservations.lombok@oberoihotels.com")
                .website("https://www.oberoihotels.com/hotels-in-lombok")
                .country("Indonesia")
                .province("Nusa Tenggara Barat")
                .city("Lombok Utara")
                .district("Tanjung")
                .postalCode("83352")
                .address("Medana Beach, Tanjung")
                .latitude(-8.3615)
                .longitude(116.1152)
                .checkInTime(LocalTime.of(14, 0))
                .checkOutTime(LocalTime.of(12, 0))
                .thumbnailUrl("https://images.unsplash.com/photo-1571003123894-1f0594d2b5d9")
                .propertyType(PropertyType.VILLA)
                .status(HotelStatus.ACTIVE)
                .build(),

            Hotel.builder()
                .name("Plataran Borobudur Resort & Spa")
                .description("Tersembunyi di antara perbukitan Menoreh dengan pemandangan Candi Borobudur yang megah, resort ini menyajikan vila gaya Jawa klasik dengan suasana alam yang asri, tenang, dan menyegarkan jiwa.")
                .starRating(5)
                .phone("+62293788888")
                .email("reservation.borobudur@plataran.com")
                .website("https://www.plataran.com/plataran-borobudur")
                .country("Indonesia")
                .province("Jawa Tengah")
                .city("Magelang")
                .district("Borobudur")
                .postalCode("56553")
                .address("Dusun Tanjungan, Desa Borobudur")
                .latitude(-7.6186)
                .longitude(110.1983)
                .checkInTime(LocalTime.of(14, 0))
                .checkOutTime(LocalTime.of(12, 0))
                .thumbnailUrl("https://images.unsplash.com/photo-1561501900-3701fa6a0864")
                .propertyType(PropertyType.VILLA)
                .status(HotelStatus.ACTIVE)
                .build(),

            Hotel.builder()
                .name("Aston Makassar Hotel & Convention Center")
                .description("Hotel bintang 4 modern di pusat kota Makassar yang berada tidak jauh dari Pantai Losari, menawarkan fasilitas lengkap mulai dari restoran tepi kolam di rooftop, ruang konvensi besar, hingga kamar stylish.")
                .starRating(4)
                .phone("+624113623222")
                .email("makassarinfo@astonhotelsinternational.com")
                .website("https://www.archipelagointernational.com/en/hotel/view/42/aston-makassar-hotel---convention-center")
                .country("Indonesia")
                .province("Sulawesi Selatan")
                .city("Makassar")
                .district("Ujung Pandang")
                .postalCode("90111")
                .address("Jl. Sultan Hasanuddin No. 10, Baru")
                .latitude(-5.1384)
                .longitude(119.4082)
                .checkInTime(LocalTime.of(14, 0))
                .checkOutTime(LocalTime.of(12, 0))
                .thumbnailUrl("https://images.unsplash.com/photo-1590490360182-c33d57733427")
                .propertyType(PropertyType.APARTMENT)
                .status(HotelStatus.ACTIVE)
                .build(),

            Hotel.builder()
                .name("Hotel Indonesia Kempinski Jakarta")
                .description("Hotel bersejarah dan ikonik yang terletak tepat di Bundaran HI Jakarta, menghadirkan kemewahan bergaya Eropa yang dipadukan dengan kehangatan budaya Indonesia serta pemandangan pusat kota yang megah.")
                .starRating(5)
                .phone("+622123583800")
                .email("info.jakarta@kempinski.com")
                .website("https://www.kempinski.com/en/hotel-indonesia-kempinski-jakarta")
                .country("Indonesia")
                .province("DKI Jakarta")
                .city("Jakarta Pusat")
                .district("Menteng")
                .postalCode("10310")
                .address("Jl. M.H. Thamrin No. 1")
                .latitude(-6.1953)
                .longitude(106.8228)
                .checkInTime(LocalTime.of(15, 0))
                .checkOutTime(LocalTime.of(12, 0))
                .thumbnailUrl("https://images.unsplash.com/photo-1551882547-ff40c63fe5fa")
                .propertyType(PropertyType.HOTEL)
                .status(HotelStatus.ACTIVE)
                .build(),

            Hotel.builder()
                .name("Maya Ubud Resort & Spa")
                .description("Resort tempat perlindungan yang tenang di tepi Lembah Sungai Petanu Ubud, dikelilingi taman tropis yang membentang luas serta menawarkan vila-vila Bali otentik yang cocok untuk penyembuhan dan relaksasi.")
                .starRating(5)
                .phone("+62361977888")
                .email("info@mayaubud.com")
                .website("https://www.mayaresorts.com/ubud")
                .country("Indonesia")
                .province("Bali")
                .city("Gianyar")
                .district("Ubud")
                .postalCode("80571")
                .address("Jl. Gunung Sari, Peliatan")
                .latitude(-8.5132)
                .longitude(115.2751)
                .checkInTime(LocalTime.of(14, 0))
                .checkOutTime(LocalTime.of(12, 0))
                .thumbnailUrl("https://images.unsplash.com/photo-1596394516093501ba68a0ba6")
                .propertyType(PropertyType.VILLA)
                .status(HotelStatus.ACTIVE)
                .build()
        );

        hotelRepository.saveAll(hotels);
        log.info("Seeded {} hotels", hotels.size());
    }
}
