package com.room_service.room.service.room_image;

import java.util.List;

import org.springframework.web.multipart.MultipartFile;

import com.room_service.room.dto.room_image.RoomImageResponse;
import com.room_service.room.dto.room_image.UpdateRoomImageRequest;


public interface RoomImageService {
    List<RoomImageResponse> uploadImages(Long roomId, List<MultipartFile> files, List<String> altTexts);

    List<RoomImageResponse> getImagesByRoomId(Long roomId);

    RoomImageResponse updateImage(Long imageId, UpdateRoomImageRequest request);

    RoomImageResponse setPrimaryImage(Long imageId);

    void deleteImage(Long imageId);
}
