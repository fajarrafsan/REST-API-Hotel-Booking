package com.room_service.room.dto.room_image;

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
public class UpdateRoomImageRequest {
    private String altText;
    private Integer displayOrder;
    private Boolean isPrimary;
}
