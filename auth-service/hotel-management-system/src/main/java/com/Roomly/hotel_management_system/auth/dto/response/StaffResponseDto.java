package com.Roomly.hotel_management_system.auth.dto.response;

import com.Roomly.hotel_management_system.user.models.Role;
import com.Roomly.hotel_management_system.user.models.UserStatus;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StaffResponseDto {
    private Long id;
    private String fullName;
    private String email;
    private Role role;
    private Long hotelId;
    private UserStatus status;
    private boolean active;
}
