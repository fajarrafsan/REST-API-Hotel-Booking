package com.room_service.room.dto.room_composition;

import com.room_service.room.model.room_composition.RoomAreaType;
import com.room_service.room.model.room_composition.RoomItemType;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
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
public class CreateRoomCompositionRequest {
    @NotNull(message = "Area type is required")
    private RoomAreaType areaType;

    @NotBlank(message = "Label is required")
    @Size(max = 100)
    private String label;

    @NotNull(message = "Item type is required")
    private RoomItemType itemType;

    @NotNull(message = "Quantity is required")
    @Min(value = 1, message = "Quantity must be at least 1")
    private Integer quantity;

    @NotNull(message = "isOptional is required")
    private Boolean isOptional;

    @Min(value = 0, message = "Display order cannot be negative")
    private Integer displayOrder;

    @Size(max = 500)
    private String notes;
}
