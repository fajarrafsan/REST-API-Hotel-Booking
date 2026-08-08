package com.room_service.room.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.room_service.room.model.room_image.RoomImage;

public interface RoomImageRepository extends JpaRepository<RoomImage, Long> {
    List<RoomImage> findByRoom_IdOrderByDisplayOrderAsc(Long roomId);

    Optional<RoomImage> findByRoom_IdAndIsPrimaryTrue(Long roomId);

    long countByRoom_Id(Long roomId);

    Optional<RoomImage> findFirstByFileHash(String fileHash);

    long countByPublicId(String publicId);

}
