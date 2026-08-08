package com.room_service.room.mapper;

import org.springframework.stereotype.Component;

import com.room_service.room.dto.room_image.RoomImageResponse;
import com.room_service.room.model.room_image.RoomImage;

@Component
public class RoomImageMapper {
    public RoomImageResponse toResponse(RoomImage image) {
        return RoomImageResponse.builder()
                .id(image.getId())
                .roomId(image.getRoom().getId())
                .imageUrl(image.getImageUrl())
                .publicId(image.getPublicId())
                .altText(image.getAltText())
                .displayOrder(image.getDisplayOrder())
                .isPrimary(image.getIsPrimary())
                .fileHash(image.getFileHash())
                .createdAt(image.getCreatedAt())
                .updatedAt(image.getUpdatedAt())
                .build();
    }
}
