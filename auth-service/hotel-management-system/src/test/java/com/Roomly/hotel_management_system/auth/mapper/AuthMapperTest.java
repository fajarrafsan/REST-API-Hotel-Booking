package com.Roomly.hotel_management_system.auth.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.Roomly.hotel_management_system.auth.dto.response.StaffResponseDto;
import com.Roomly.hotel_management_system.auth.dto.response.AuthResponseDto;
import com.Roomly.hotel_management_system.user.models.Role;
import com.Roomly.hotel_management_system.user.models.User;
import com.Roomly.hotel_management_system.user.models.UserStatus;

class AuthMapperTest {

    private final AuthMapper authMapper = new AuthMapper();

    @Test
    void mapsActiveStatusToActiveBooleanAndPreservesStatus() {
        User user = staffWithStatus(UserStatus.ACTIVE);

        StaffResponseDto response = authMapper.toStaffResponse(user);

        assertThat(response.getStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(response.isActive()).isTrue();
    }

    @Test
    void mapsInactiveStatusToInactiveBooleanAndPreservesStatus() {
        User user = staffWithStatus(UserStatus.INACTIVE);

        StaffResponseDto response = authMapper.toStaffResponse(user);

        assertThat(response.getStatus()).isEqualTo(UserStatus.INACTIVE);
        assertThat(response.isActive()).isFalse();
    }

    @Test
    void authResponseIncludesStaffHotelScope() {
        User user = staffWithStatus(UserStatus.ACTIVE);

        AuthResponseDto response = authMapper.toAuthResponse(user);

        assertThat(response.getHotelId()).isEqualTo(42L);
    }

    private User staffWithStatus(UserStatus status) {
        return User.builder()
                .id(7L)
                .fullName("Roomly Staff")
                .email("staff@roomly.test")
                .role(Role.HOUSEKEEPING)
                .hotelId(42L)
                .status(status)
                .build();
    }
}
