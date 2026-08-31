package com.room_service.room.seeder;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.room_service.room.model.room.Room;
import com.room_service.room.model.room_image.RoomImage;
import com.room_service.room.repository.RoomImageRepository;
import com.room_service.room.repository.RoomRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Seeder untuk tabel {@code room_images}.
 *
 * <p>Berjalan setelah {@link RoomSeeder} (@Order 2). Menyimpan dua URL aset
 * lokal per kamar untuk seluruh hotel (selaras {@code HotelSeeder}). File
 * berada di frontend {@code public/images/seed/rooms}, sehingga katalog tidak
 * bergantung pada hotlink atau koneksi internet.</p>
 *
 * <p>Hanya menambah galeri untuk kamar yang belum memiliki gambar.</p>
 */
@Component
@ConditionalOnProperty(name = "app.seeder.enabled", havingValue = "true")
@Order(2)
@RequiredArgsConstructor
@Slf4j
public class RoomImageSeeder implements CommandLineRunner {

    private final RoomImageRepository roomImageRepository;
    private final RoomRepository roomRepository;

    private static final Map<String, String[]> TIER_URLS = Map.of(
            "standard", new String[] {
                    "/images/seed/rooms/standard-1.jpg",
                    "/images/seed/rooms/standard-2.jpg"
            },
            "deluxe", new String[] {
                    "/images/seed/rooms/deluxe-1.jpg",
                    "/images/seed/rooms/deluxe-2.jpg"
            },
            "executive", new String[] {
                    "/images/seed/rooms/executive-1.jpg",
                    "/images/seed/rooms/executive-2.jpg"
            },
            "suite", new String[] {
                    "/images/seed/rooms/suite-1.jpg",
                    "/images/seed/rooms/suite-2.jpg"
            },
            "villa", new String[] {
                    "/images/seed/rooms/villa-1.jpg",
                    "/images/seed/rooms/villa-2.jpg"
            },
            "apartment", new String[] {
                    "/images/seed/rooms/apartment-1.jpg",
                    "/images/seed/rooms/apartment-2.jpg"
            },
            "default", new String[] {
                    "/images/seed/rooms/standard-1.jpg",
                    "/images/seed/rooms/standard-2.jpg"
            });

    @Override
    public void run(String... args) {
        List<Room> rooms = roomRepository.findAll();
        if (rooms.isEmpty()) {
            log.warn("[Seeder] No rooms found, skipping room image seed");
            return;
        }

        List<RoomImage> images = new ArrayList<>();
        for (Room room : rooms) {
            if (roomImageRepository.countByRoom_Id(room.getId()) > 0) {
                continue;
            }
            String[] urls = resolveUrls(room.getRoomName());
            for (int i = 0; i < urls.length; i++) {
                images.add(RoomImage.builder()
                        .room(room)
                        .imageUrl(urls[i])
                        .publicId(null)
                        .altText(room.getRoomName() + (i == 0 ? " — primary view" : " — alternate view"))
                        .displayOrder(i + 1)
                        .isPrimary(i == 0)
                        .fileHash(null)
                        .build());
            }
        }

        if (!images.isEmpty()) {
            roomImageRepository.saveAll(images);
        }
        log.info("[Seeder] Seeded {} local room images for {} rooms", images.size(), rooms.size());
    }

    private String[] resolveUrls(String roomName) {
        String name = roomName == null ? "" : roomName.toLowerCase(Locale.ROOT);
        if (name.contains("villa") || name.contains("bungalow") || name.contains("cottage")) {
            return TIER_URLS.get("villa");
        }
        if (name.contains("apartment") || name.contains("studio") || name.contains("loft")) {
            return TIER_URLS.get("apartment");
        }
        if (name.contains("presidential") || name.contains("suite")) {
            return TIER_URLS.get("suite");
        }
        if (name.contains("executive")) {
            return TIER_URLS.get("executive");
        }
        if (name.contains("deluxe") || name.contains("superior") || name.contains("premium")) {
            return TIER_URLS.get("deluxe");
        }
        if (name.contains("standard") || name.contains("classic") || name.contains("guest")) {
            return TIER_URLS.get("standard");
        }
        return TIER_URLS.get("default");
    }
}
