package com.room_service.room.dto.room_image;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoomImageResponse {
    private Long id;
    private Long roomId;
    private String imageUrl;
    private String publicId;
    private String altText;
    private Integer displayOrder;
    private Boolean isPrimary;
    private String fileHash;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
