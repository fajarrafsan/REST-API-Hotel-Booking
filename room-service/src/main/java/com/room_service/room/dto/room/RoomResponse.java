package com.room_service.room.dto.room;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.room_service.room.dto.room_policy.RoomPolicyGroupResponse;
import com.room_service.room.model.room.RoomStatus;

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
public class RoomResponse {

    private Long id;
    private Long hotelId;
    private String hotelName;

    private String roomName;
    private String description;
    private BigDecimal basePrice;
    private Integer maxOccupancy;
    private Integer capacityAdult;
    private Integer capacityChild;
    private Integer totalBeds;
    private Double roomSize;
    private String roomSizeUnit;
    private String viewType;
    private RoomStatus status;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private List<RoomPolicyGroupResponse> policies;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
