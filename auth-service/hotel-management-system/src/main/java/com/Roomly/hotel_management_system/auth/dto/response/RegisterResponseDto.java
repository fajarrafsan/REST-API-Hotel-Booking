package com.Roomly.hotel_management_system.auth.dto.response;

import com.Roomly.hotel_management_system.user.models.Role;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RegisterResponseDto {
    private Long id;
    private String fullName;
    private String email;
    private Role role;
}
