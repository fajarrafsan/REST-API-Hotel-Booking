package com.roomly.housekeeping.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import com.common.security.jwt.UserPrincipal;
import com.roomly.housekeeping.model.HousekeepingTask;

class HousekeepingAccessGuardTest {

    private final HousekeepingAccessGuard guard = new HousekeepingAccessGuard();

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void receptionistCannotRequestAnotherHotel() {
        UserPrincipal actor = authenticate(9L, "RECEPTIONIST", 42L);

        assertThatThrownBy(() -> guard.resolveHotelScope(77L, actor))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void workerCanOnlyStartTaskAsSelf() {
        UserPrincipal actor = authenticate(9L, "HOUSEKEEPING", 42L);
        HousekeepingTask task = HousekeepingTask.builder().id(3L).hotelId(42L).build();

        assertThat(guard.resolveStartAssignee(task, null, actor)).isEqualTo(9L);
        assertThatThrownBy(() -> guard.resolveStartAssignee(task, 10L, actor))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void operationalRoleCannotReadTaskFromAnotherHotel() {
        UserPrincipal actor = authenticate(9L, "MAINTENANCE", 42L);
        HousekeepingTask task = HousekeepingTask.builder().id(3L).hotelId(77L).build();

        assertThatThrownBy(() -> guard.validateTaskScope(task, actor))
                .isInstanceOf(AccessDeniedException.class);
    }

    private UserPrincipal authenticate(Long userId, String role, Long hotelId) {
        UserPrincipal principal = new UserPrincipal(userId, "staff@roomly.test", role, hotelId);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null));
        return principal;
    }
}
