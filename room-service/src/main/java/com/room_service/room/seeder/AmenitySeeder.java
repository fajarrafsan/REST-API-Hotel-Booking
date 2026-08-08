package com.room_service.room.seeder;

import java.util.ArrayList;
import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.room_service.room.model.amenity.Amenity;
import com.room_service.room.model.amenity.AmenityGroup;
import com.room_service.room.model.amenity.AmenityStatus;
import com.room_service.room.repository.AmenityRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Seeder untuk tabel {@code amenities}.
 *
 * <p>Berjalan setelah seeder room (@Order 5). Menyediakan katalog fasilitas
 * master (Wi-Fi, AC, TV, dll) yang dikelompokkan ke dalam {@link AmenityGroup}
 * (TOP/ROOM/BATHROOM/VIEW/FOOD/ACCESSIBILITY/SAFETY/ENTERTAINMENT).</p>
 *
 * <p>Hanya berjalan jika tabel {@code amenities} masih kosong.</p>
 */
@Component
@ConditionalOnProperty(name = "app.seeder.enabled", havingValue = "true")
@Order(5)
@RequiredArgsConstructor
@Slf4j
public class AmenitySeeder implements CommandLineRunner {

    private final AmenityRepository amenityRepository;

    /**
     * Entry point seeder: buat daftar amenity master.
     */
    @Override
    public void run(String... args) {
        if (amenityRepository.count() > 0) {
            log.info("[Seeder] Amenities already exist, skipping");
            return;
        }

        List<Amenity> amenities = new ArrayList<>();
        int order = 0;

        addAmenity(amenities, "Free Wi-Fi", "wifi", AmenityGroup.TOP, "High-speed internet access in room", ++order);
        addAmenity(amenities, "Swimming Pool", "pool", AmenityGroup.TOP, "Outdoor swimming pool access", ++order);
        addAmenity(amenities, "Fitness Center", "dumbbell", AmenityGroup.TOP, "24-hour gym access", ++order);

        addAmenity(amenities, "Air Conditioning", "air-cond", AmenityGroup.ROOM, "Individually controlled AC", ++order);
        addAmenity(amenities, "Smart TV", "tv", AmenityGroup.ROOM, "Smart TV with streaming apps", ++order);
        addAmenity(amenities, "Coffee Machine", "coffee", AmenityGroup.ROOM, "In-room coffee machine", ++order);
        addAmenity(amenities, "Minibar", "minibar", AmenityGroup.ROOM, "Complimentary minibar", ++order);
        addAmenity(amenities, "Hair Dryer", "hair-dryer", AmenityGroup.ROOM, "Professional hair dryer", ++order);
        addAmenity(amenities, "Safety Deposit Box", "safe", AmenityGroup.ROOM, "In-room electronic safe", ++order);
        addAmenity(amenities, "Daily Housekeeping", "broom", AmenityGroup.ROOM, "Daily cleaning service", ++order);
        addAmenity(amenities, "Work Desk", "desk", AmenityGroup.ROOM, "Ergonomic workspace", ++order);

        addAmenity(amenities, "Rain Shower", "shower", AmenityGroup.BATHROOM, "Rain shower head", ++order);
        addAmenity(amenities, "Bathtub", "bathtub", AmenityGroup.BATHROOM, "Separate bathtub", ++order);
        addAmenity(amenities, "Luxury Toiletries", "toiletries", AmenityGroup.BATHROOM, "Premium toiletries", ++order);
        addAmenity(amenities, "Bathrobe & Slippers", "robe", AmenityGroup.BATHROOM, "Complimentary bathrobe", ++order);

        addAmenity(amenities, "City View", "city-view", AmenityGroup.VIEW, "Scenic city view", ++order);
        addAmenity(amenities, "Ocean View", "ocean-view", AmenityGroup.VIEW, "Scenic ocean view", ++order);
        addAmenity(amenities, "Garden View", "garden-view", AmenityGroup.VIEW, "Scenic garden view", ++order);
        addAmenity(amenities, "Pool View", "pool-view", AmenityGroup.VIEW, "Scenic pool view", ++order);

        addAmenity(amenities, "Breakfast Included", "breakfast", AmenityGroup.FOOD, "Daily breakfast buffet", ++order);
        addAmenity(amenities, "Room Service", "room-service", AmenityGroup.FOOD, "24-hour room service", ++order);

        addAmenity(amenities, "Wheelchair Access", "wheelchair", AmenityGroup.ACCESSIBILITY,
                "Accessible room design", ++order);
        addAmenity(amenities, "Elevator Access", "elevator", AmenityGroup.ACCESSIBILITY, "Direct elevator access", ++order);

        addAmenity(amenities, "Fire Extinguisher", "fire-ext", AmenityGroup.SAFETY, "In-room fire extinguisher", ++order);
        addAmenity(amenities, "Smoke Detector", "smoke", AmenityGroup.SAFETY, "Smoke detection system", ++order);
        addAmenity(amenities, "24-Hour Security", "security", AmenityGroup.SAFETY, "24-hour security", ++order);

        addAmenity(amenities, "Netflix", "netflix", AmenityGroup.ENTERTAINMENT, "Netflix on smart TV", ++order);
        addAmenity(amenities, "Board Games", "games", AmenityGroup.ENTERTAINMENT, "In-room board games", ++order);

        amenityRepository.saveAll(amenities);
        log.info("[Seeder] Seeded {} amenities", amenities.size());
    }

    /**
     * Helper pembuat satu baris amenity.
     */
    private void addAmenity(List<Amenity> amenities, String name, String icon, AmenityGroup group,
            String description, int order) {
        amenities.add(Amenity.builder()
                .name(name)
                .icon(icon)
                .amenityGroup(group)
                .description(description)
                .displayOrder(order)
                .status(AmenityStatus.ACTIVE)
                .build());
    }
}
