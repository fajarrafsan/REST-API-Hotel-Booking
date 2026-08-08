package com.hotel_service.hotel.seeder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.hotel_service.common.util.ImageHashUtil;
import com.hotel_service.hotel.models.Hotel;
import com.hotel_service.hotel.models.HotelImage;
import com.hotel_service.hotel.repository.HotelImageRepository;
import com.hotel_service.hotel.repository.HotelRepository;
import com.hotel_service.hotel.services.CloudinaryService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@Order(2)
@RequiredArgsConstructor
@Slf4j
public class HotelImageSeeder implements CommandLineRunner {

    private final HotelImageRepository hotelImageRepository;
    private final HotelRepository hotelRepository;
    private final CloudinaryService cloudinaryService;

    @Value("${app.seeder.image.base-path}")
    private String imageBasePath;

    @Override
    public void run(String... args) {
        if (hotelImageRepository.count() > 0) {
            return;
        }

        seedAyanaImages();
        seedMuliaImages();

        log.info("Seeded hotel images");
    }

    private void seedAyanaImages() {
        Optional<Hotel> hotelOpt = hotelRepository.findByName("AYANA Resort Bali");
        if (hotelOpt.isEmpty()) {
            log.warn("AYANA Resort Bali not found, skipping image seed");
            return;
        }

        Hotel hotelAyana = hotelOpt.get();
        String hotelFolder = "Ayana hotel";
        long hotelId = hotelAyana.getId();

        List<ImageData> imageDataList = List.of(
                new ImageData("licensed-image.jpg", "Pemandangan Tebing dan Laut Teluk Jimbaran AYANA Resort Bali", 1,
                        true),
                new ImageData("licensed-image (1).jpg", "Area Sunset di Rock Bar AYANA Resort Bali", 2, false),
                new ImageData("licensed-image (2).jpg", "Vila Mewah Pemandangan Samudra dengan Kolam Renang Pribadi", 3,
                        false),
                new ImageData("licensed-image (3).jpg",
                        "Kolam Renang Infinity dengan Pemandangan Langsung ke Samudra Hindia", 4, false),
                new ImageData("licensed-image (6).jpg", "Akses Pantai Eksklusif Kubu Beach AYANA Bali", 5, false));

        List<HotelImage> images = uploadAndBuildImages(hotelAyana, hotelId, hotelFolder, imageDataList);
        hotelImageRepository.saveAll(images);
        log.info("Seeded {} images for AYANA Resort Bali", images.size());
    }

    private void seedMuliaImages() {
        Optional<Hotel> hotelOpt = hotelRepository.findByName("Hotel Mulia Senayan Jakarta");
        if (hotelOpt.isEmpty()) {
            log.warn("Hotel Mulia Senayan Jakarta not found, skipping image seed");
            return;
        }

        String hotelFolder = "Mulia Hotel";
        Path folderPath = Paths.get(imageBasePath, hotelFolder);
        if (!Files.exists(folderPath)) {
            log.warn("Mulia image folder not found at: {}, skipping. Add images later and restart.", folderPath);
            return;
        }

        Hotel hotelMulia = hotelOpt.get();
        long hotelId = hotelMulia.getId();

        List<ImageData> imageDataList = List.of(
                new ImageData("licensed-image (4).jpg", "Tampak luar bangunan Hotel Mulia Senayan Jakarta", 1, true),
                new ImageData("licensed-image.jpg", "Kamar tidur mewah di Hotel Mulia Senayan Jakarta", 2, false),
                new ImageData("images.jpg", "Restoran The Cafe di Hotel Mulia Senayan Jakarta", 3, false),
                new ImageData("licensed-image (1).jpg", "Kolam renang outdoor di Hotel Mulia Senayan Jakarta", 4,
                        false));

        List<HotelImage> images = uploadAndBuildImages(hotelMulia, hotelId, hotelFolder, imageDataList);
        hotelImageRepository.saveAll(images);
        log.info("Seeded {} images for Hotel Mulia Senayan Jakarta", images.size());
    }

    private List<HotelImage> uploadAndBuildImages(Hotel hotel, long hotelId, String hotelFolder,
            List<ImageData> imageDataList) {
        List<HotelImage> images = new ArrayList<>();
        String cloudinaryFolder = "roomly/hotels/" + hotelId;

        for (ImageData data : imageDataList) {
            Path filePath = Paths.get(imageBasePath, hotelFolder, data.fileName);

            if (!Files.exists(filePath)) {
                log.warn("Image file not found: {}, skipping", filePath);
                continue;
            }

            try {
                byte[] fileBytes = Files.readAllBytes(filePath);
                String fileHash = ImageHashUtil.computeSha256(fileBytes);

                Map<?, ?> uploadResult = cloudinaryService.uploadImage(fileBytes, cloudinaryFolder);
                String imageUrl = (String) uploadResult.get("secure_url");
                String publicId = (String) uploadResult.get("public_id");

                HotelImage image = HotelImage.builder()
                        .hotel(hotel)
                        .imageUrl(imageUrl)
                        .publicId(publicId)
                        .altText(data.altText)
                        .displayOrder(data.displayOrder)
                        .isPrimary(data.isPrimary)
                        .fileHash(fileHash)
                        .build();

                images.add(image);
                log.info("Uploaded {} -> Cloudinary: {}", data.fileName, publicId);

            } catch (IOException e) {
                log.error("Failed to read or upload image: {}", filePath, e);
            }
        }

        return images;
    }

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
