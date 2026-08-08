package com.roomly.notification.client.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class InternalUserResponse {

    private Long id;
    private String fullName;
    private String email;
    private String role;
    private Long hotelId;
    private String status;
}
