package com.roomly.housekeeping.client.dto;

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
public class InternalUserResponse {
    private Long id;
    private String fullName;
    private String email;
    private String role;
    private Long hotelId;
    private String status;
}
