package com.hotel_service.hotel.seeder;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.hotel_service.hotel.models.Facility;
import com.hotel_service.hotel.models.Hotel;
import com.hotel_service.hotel.models.HotelFacility;
import com.hotel_service.hotel.models.HotelStatus;
import com.hotel_service.hotel.repository.FacilityRepository;
import com.hotel_service.hotel.repository.HotelFacilityRepository;
import com.hotel_service.hotel.repository.HotelRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@Order(4)
@RequiredArgsConstructor
@Slf4j
public class HotelFacilitySeeder implements CommandLineRunner{
    private final HotelFacilityRepository hotelFacilityRepository;
    private final HotelRepository hotelRepository;
    private final FacilityRepository facilityRepository;

    @Override
    public void run(String... args) {
        seedAllHotelFacilities();
        seedDefaultFacilitiesForEveryActiveHotel();
        log.info("Ensured hotel facilities exist for every active hotel");
    }

    private void seedAllHotelFacilities() {
        List<HotelFacility> all = new ArrayList<>();

        all.addAll(seedHotel("Hotel Mulia Senayan Jakarta",
            "Lobby Lounge", "Concierge", "24-Hour Front Desk",
            "Free Wi-Fi", "Business Center",
            "Breakfast Buffet", "Room Service", "Minibar",
            "Gym / Fitness Center", "Spa",
            "Swimming Pool",
            "Meeting Room", "Ballroom",
            "Airport Shuttle", "Valet Parking",
            "24-Hour Security", "In-Room Safe",
            "Restaurant", "Bar & Lounge"
        ));

        all.addAll(seedHotel("AYANA Resort Bali",
            "Lobby Lounge", "Concierge", "24-Hour Front Desk",
            "Free Wi-Fi",
            "Breakfast Buffet", "Room Service", "Minibar",
            "Gym / Fitness Center",
            "Spa", "Sauna", "Steam Room",
            "Swimming Pool", "Kids Pool", "Beach Access",
            "Airport Shuttle", "Valet Parking",
            "Kids Club",
            "24-Hour Security", "In-Room Safe",
            "Restaurant", "Bar & Lounge", "Rooftop Dining"
        ));

        all.addAll(seedHotel("Hotel Tentrem Yogyakarta",
            "Lobby Lounge", "Concierge", "24-Hour Front Desk",
            "Free Wi-Fi",
            "Breakfast Buffet", "Room Service", "Minibar",
            "Yoga Studio",
            "Spa", "Sauna",
            "Swimming Pool",
            "Airport Shuttle", "Valet Parking",
            "24-Hour Security", "In-Room Safe",
            "Restaurant"
        ));

        all.addAll(seedHotel("JW Marriott Hotel Medan",
            "Lobby Lounge", "Concierge", "24-Hour Front Desk",
            "Free Wi-Fi", "Business Center",
            "Breakfast Buffet", "Room Service", "Minibar",
            "Gym / Fitness Center", "Spa",
            "Swimming Pool",
            "Meeting Room", "Ballroom",
            "Airport Shuttle", "Valet Parking",
            "24-Hour Security", "In-Room Safe",
            "Restaurant", "Bar & Lounge"
        ));

        all.addAll(seedHotel("The Westin Surabaya",
            "Lobby Lounge", "Concierge", "24-Hour Front Desk",
            "Free Wi-Fi", "Business Center",
            "Breakfast Buffet", "Room Service", "Minibar",
            "Gym / Fitness Center", "Spa",
            "Swimming Pool",
            "Meeting Room",
            "Valet Parking",
            "Wheelchair Accessible",
            "24-Hour Security", "In-Room Safe",
            "Restaurant", "Bar & Lounge"
        ));

        all.addAll(seedHotel("The Oberoi Beach Resort Lombok",
            "Lobby Lounge", "Concierge", "24-Hour Front Desk",
            "Free Wi-Fi",
            "Breakfast Buffet", "Room Service", "Minibar",
            "Gym / Fitness Center",
            "Spa", "Sauna", "Steam Room",
            "Swimming Pool", "Kids Pool", "Beach Access", "Tennis Court",
            "Airport Shuttle", "Valet Parking",
            "Kids Club",
            "24-Hour Security", "In-Room Safe",
            "Restaurant", "Bar & Lounge"
        ));

        all.addAll(seedHotel("Plataran Borobudur Resort & Spa",
            "Lobby Lounge", "Concierge", "24-Hour Front Desk",
            "Free Wi-Fi",
            "Breakfast Buffet", "Room Service", "Minibar",
            "Yoga Studio",
            "Spa", "Sauna", "Steam Room",
            "Swimming Pool", "Tennis Court",
            "Airport Shuttle", "Valet Parking",
            "Kids Club",
            "24-Hour Security", "In-Room Safe",
            "Restaurant"
        ));

        all.addAll(seedHotel("Aston Makassar Hotel & Convention Center",
            "Lobby Lounge", "Concierge", "24-Hour Front Desk",
            "Free Wi-Fi", "Business Center",
            "Breakfast Buffet", "Room Service", "Minibar",
            "Gym / Fitness Center",
            "Swimming Pool",
            "Meeting Room", "Ballroom",
            "Valet Parking",
            "24-Hour Security", "In-Room Safe",
            "Restaurant", "Bar & Lounge"
        ));

        all.addAll(seedHotel("Hotel Indonesia Kempinski Jakarta",
            "Lobby Lounge", "Concierge", "24-Hour Front Desk",
            "Free Wi-Fi", "Business Center",
            "Breakfast Buffet", "Room Service", "Minibar",
            "Gym / Fitness Center",
            "Spa", "Sauna",
            "Swimming Pool",
            "Meeting Room", "Ballroom",
            "Airport Shuttle", "Valet Parking",
            "Wheelchair Accessible",
            "24-Hour Security", "In-Room Safe",
            "Restaurant", "Bar & Lounge", "Rooftop Dining"
        ));

        all.addAll(seedHotel("Maya Ubud Resort & Spa",
            "Lobby Lounge", "Concierge", "24-Hour Front Desk",
            "Free Wi-Fi",
            "Breakfast Buffet", "Room Service", "Minibar",
            "Gym / Fitness Center", "Yoga Studio",
            "Spa", "Sauna", "Steam Room",
            "Swimming Pool", "Kids Pool", "Tennis Court",
            "Airport Shuttle", "Valet Parking",
            "Kids Club", "Babysitting Service",
            "24-Hour Security", "In-Room Safe",
            "Restaurant", "Bar & Lounge"
        ));

        hotelFacilityRepository.saveAll(all);
        log.info("Seeded {} hotel-facility assignments", all.size());
    }

    /**
     * Gives hotels that are not part of the hand-curated catalog a dependable
     * baseline facility set. The explicit hotel definitions above already
     * contain this subset, so the per-relation existence check keeps reruns
     * idempotent for both old and newly added hotels.
     */
    private void seedDefaultFacilitiesForEveryActiveHotel() {
        String[] defaults = {
            "Lobby Lounge", "24-Hour Front Desk", "Free Wi-Fi",
            "Breakfast Buffet", "Room Service", "Swimming Pool",
            "24-Hour Security", "Restaurant"
        };

        List<HotelFacility> all = new ArrayList<>();
        for (Hotel hotel : hotelRepository.findAll()) {
            if (hotel.getStatus() == HotelStatus.ACTIVE) {
                all.addAll(seedHotel(hotel.getName(), defaults));
            }
        }

        hotelFacilityRepository.saveAll(all);
        log.info("Seeded {} default hotel-facility assignments", all.size());
    }

    private List<HotelFacility> seedHotel(String hotelName, String... facilityNames) {
        Optional<Hotel> hotelOpt = hotelRepository.findByName(hotelName);
        if (hotelOpt.isEmpty()) {
            log.warn("Hotel not found: {}, skipping facility seed", hotelName);
            return List.of();
        }

        Hotel hotel = hotelOpt.get();
        List<HotelFacility> list = new ArrayList<>();

        for (String facilityName : facilityNames) {
            Optional<Facility> facilityOpt = facilityRepository.findByNameIgnoreCase(facilityName);
            if (facilityOpt.isEmpty()) {
                log.warn("Facility not found: {}, skipping", facilityName);
                continue;
            }

            Facility facility = facilityOpt.get();
            if (hotelFacilityRepository.existsByHotelIdAndFacilityId(hotel.getId(), facility.getId())) {
                continue;
            }

            list.add(HotelFacility.builder()
                    .hotel(hotel)
                    .facility(facility)
                    .build());
        }

        log.info("Assigned {} facilities to {}", list.size(), hotelName);
        return list;
    }
}
