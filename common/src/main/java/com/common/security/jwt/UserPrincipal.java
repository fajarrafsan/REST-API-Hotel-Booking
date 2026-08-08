package com.common.security.jwt;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class UserPrincipal {
    private Long userId;
    private String email;
    private String role;
    private Long hotelId;
}
