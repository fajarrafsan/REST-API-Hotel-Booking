package com.room_service.room.seeder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.room_service.common.ImageHashUtil;
import com.room_service.room.model.room.Room;
import com.room_service.room.model.room_image.RoomImage;
import com.room_service.room.repository.RoomImageRepository;
import com.room_service.room.repository.RoomRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Seeder untuk tabel {@code room_images}.
 *
 * <p>Berjalan setelah {@link RoomSeeder} (@Order 2). Mengunggah file gambar
 * lokal dari direktori {@code app.seeder.image.base-path} ke Cloudinary,
 * lalu menyimpan URL + publicId ke tabel {@code room_images}.</p>
 *
 * <p>Hanya berjalan jika tabel {@code room_images} masih kosong. Jika folder
 * gambar tidak ditemukan atau upload gagal, kamar dilewati tanpa membuat
 * error (logged as warning).</p>
 */
@Component
@ConditionalOnProperty(name = "app.seeder.enabled", havingValue = "true")
@Order(2)
@RequiredArgsConstructor
@Slf4j
public class RoomImageSeeder implements CommandLineRunner {

    private final RoomImageRepository roomImageRepository;
    private final RoomRepository roomRepository;
    private final JdbcTemplate jdbcTemplate;
    private final Cloudinary cloudinary;

    @Value("${app.seeder.image.base-path}")
    private String imageBasePath;

    /**
     * Entry point seeder: seed gambar untuk kamar-kamar Hotel Mulia Senayan Jakarta.
     */
    @Override
    public void run(String... args) {
        if (roomImageRepository.count() > 0) {
            return;
        }

        seedMuliaRoomImages();

        log.info("Seeded room images");
    }

    /**
     * Mengunggah gambar kamar Hotel Mulia ke Cloudinary.
     * Memetakan nama kamar ke file gambar lokal, lalu menyimpan hasil upload.
     */
    private void seedMuliaRoomImages() {
        String hotelFolder = "Mulia Hotel/room";
        Path folderPath = Paths.get(imageBasePath, hotelFolder);
        if (!Files.exists(folderPath)) {
            log.warn("Mulia room image folder not found at: {}, skipping", folderPath);
            return;
        }

        List<Map<String, Object>> rooms = jdbcTemplate.queryForList(
                "SELECT id, hotel_id, room_name FROM rooms WHERE hotel_id = (SELECT id FROM hotels WHERE name = 'Hotel Mulia Senayan Jakarta') ORDER BY room_name");

        if (rooms.isEmpty()) {
            log.warn("No rooms found for Hotel Mulia Senayan Jakarta, skipping room image seed");
            return;
        }

        Map<String, ImageData> fileMapping = new HashMap<>();
        fileMapping.put("Standard Room", new ImageData("standar room.jpg", "Kamar standar mewah dengan pemandangan kota", 1, true));
        fileMapping.put("Deluxe Room", new ImageData("deluxe room.jpg", "Kamar deluxe dengan area duduk dan pemandangan taman", 1, true));
        fileMapping.put("Executive Room", new ImageData("executive room.jpg", "Kamar executive dengan akses lounge dan fasilitas premium", 1, true));
        fileMapping.put("Junior Suite", new ImageData("junior suite.jpg", "Suite mewah dengan ruang tamu terpisah dan pemandangan kota", 1, true));
        fileMapping.put("Executive Suite", new ImageData("executive suite.jpg", "Suite executive dengan ruang tamu luas dan pemandangan kota", 1, true));
        fileMapping.put("Presidential Suite", new ImageData("presidential suite.jpg", "Suite presiden termewah dengan butler service", 1, true));

        List<RoomImage> allImages = new ArrayList<>();

        for (Map<String, Object> room : rooms) {
            Long roomId = ((Number) room.get("id")).longValue();
            String roomName = (String) room.get("room_name");

            ImageData imageData = fileMapping.get(roomName);
            if (imageData == null) {
                log.warn("No image mapping found for room: {}, skipping", roomName);
                continue;
            }

            Path filePath = Paths.get(imageBasePath, hotelFolder, imageData.fileName);
            if (!Files.exists(filePath)) {
                log.warn("Image file not found: {}, skipping", filePath);
                continue;
            }

            try {
                byte[] fileBytes = Files.readAllBytes(filePath);
                String fileHash = ImageHashUtil.computeSha256(fileBytes);

                Map<?, ?> uploadResult = cloudinary.uploader().upload(fileBytes,
                        ObjectUtils.asMap("folder", "roomly/rooms/" + roomId));
                String imageUrl = (String) uploadResult.get("secure_url");
                String publicId = (String) uploadResult.get("public_id");

                Room roomEntity = roomRepository.findById(roomId).orElse(null);
                if (roomEntity == null) {
                    log.warn("Room entity not found for ID: {}, skipping", roomId);
                    continue;
                }

                RoomImage roomImage = RoomImage.builder()
                        .room(roomEntity)
                        .imageUrl(imageUrl)
                        .publicId(publicId)
                        .altText(imageData.altText)
                        .displayOrder(imageData.displayOrder)
                        .isPrimary(imageData.isPrimary)
                        .fileHash(fileHash)
                        .build();

                allImages.add(roomImage);
                log.info("Uploaded {} -> Cloudinary: {}", imageData.fileName, publicId);

            } catch (IOException e) {
                log.error("Failed to read or upload image: {}", filePath, e);
            }
        }

        roomImageRepository.saveAll(allImages);
        log.info("Seeded {} room images for Hotel Mulia", allImages.size());
    }

    /**
     * Metadata satu file gambar: nama file lokal, alt text, urutan tampil, dan flag primary.
     */
    private static class ImageData {
        final String fileName;
        final String altText;
        final int displayOrder;
        final boolean isPrimary;

        ImageData(String fileName, String altText, int displayOrder, boolean isPrimary) {
            this.fileName = fileName;
            this.altText = altText;
            this.displayOrder = displayOrder;
            this.isPrimary = isPrimary;
        }
    }
}