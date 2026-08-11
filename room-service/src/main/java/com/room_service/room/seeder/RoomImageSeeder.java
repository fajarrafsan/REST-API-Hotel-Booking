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
 * <p>Berjalan setelah {@link RoomSeeder} (@Order 2). Menyimpan 1–2 URL Unsplash
 * per kamar untuk seluruh hotel (selaras {@code HotelSeeder}), tanpa upload
 * Cloudinary atau folder lokal — andal di Docker.</p>
 *
 * <p>Hanya berjalan jika {@code room_images} masih kosong.</p>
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
                    "https://images.unsplash.com/photo-1631049307264-da0ec9d70304",
                    "https://images.unsplash.com/photo-1611892440504-42a792e24d32"
            },
            "deluxe", new String[] {
                    "https://images.unsplash.com/photo-1590490360182-c33d57733427",
                    "https://images.unsplash.com/photo-1566665797739-1674de7a421a"
            },
            "executive", new String[] {
                    "https://images.unsplash.com/photo-1582719478250-c89cae4dc85b",
                    "https://images.unsplash.com/photo-1578683010236-d716f9a3f461"
            },
            "suite", new String[] {
                    "https://images.unsplash.com/photo-1631049035182-249067d761bd",
                    "https://images.unsplash.com/photo-1618773928121-c32242e63f39"
            },
            "villa", new String[] {
                    "https://images.unsplash.com/photo-1582268611958-ebfd161ef9cf",
                    "https://images.unsplash.com/photo-1600596542815-ffad4c1539a9"
            },
            "apartment", new String[] {
                    "https://images.unsplash.com/photo-1502672260266-1c1ef2d93688",
                    "https://images.unsplash.com/photo-1522708323590-d24dbb6b0267"
            },
            "default", new String[] {
                    "https://images.unsplash.com/photo-1566073771259-6a8506099945",
                    "https://images.unsplash.com/photo-1551882547-ff40c63fe5fa"
            });

    @Override
    public void run(String... args) {
        if (roomImageRepository.count() > 0) {
            log.info("[Seeder] Room images already exist, skipping");
            return;
        }

        List<Room> rooms = roomRepository.findAll();
        if (rooms.isEmpty()) {
            log.warn("[Seeder] No rooms found, skipping room image seed");
            return;
        }

        List<RoomImage> images = new ArrayList<>();
        for (Room room : rooms) {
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

        roomImageRepository.saveAll(images);
        log.info("[Seeder] Seeded {} room images for {} rooms (Unsplash CDN)", images.size(), rooms.size());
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
