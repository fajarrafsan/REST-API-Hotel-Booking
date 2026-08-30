package com.roomly.housekeeping.controller;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

import com.roomly.housekeeping.dto.request.CreateHousekeepingTaskRequest;
import com.roomly.housekeeping.dto.request.UpdateHousekeepingTaskRequest;
import com.roomly.housekeeping.model.Status;

class HousekeepingControllerRoleTest {

    @Test
    void readsAreAvailableToAllOperationalRoles() throws Exception {
        assertRoles(method("getTasks", Status.class, Long.class, Long.class),
                "ADMIN", "RECEPTIONIST", "HOUSEKEEPING", "MAINTENANCE");
        assertRoles(method("getTasksByRoomUnitId", Long.class),
                "ADMIN", "RECEPTIONIST", "HOUSEKEEPING", "MAINTENANCE");
        assertRoles(method("getPendingTasks"),
                "ADMIN", "RECEPTIONIST", "HOUSEKEEPING", "MAINTENANCE");
    }

    @Test
    void taskAdministrationIsLimitedToAdminAndReceptionist() throws Exception {
        assertRoles(method("createTask", CreateHousekeepingTaskRequest.class), "ADMIN", "RECEPTIONIST");
        assertRoles(method("cancelTask", Long.class), "ADMIN", "RECEPTIONIST");
        assertRoles(method("updateTask", Long.class, UpdateHousekeepingTaskRequest.class),
                "ADMIN", "RECEPTIONIST");
    }

    @Test
    void taskExecutionIsAvailableToCleaningAndMaintenanceTeams() throws Exception {
        assertRoles(method("startTask", Long.class, Long.class), "ADMIN", "HOUSEKEEPING", "MAINTENANCE");
        assertRoles(method("completeTask", Long.class), "ADMIN", "HOUSEKEEPING", "MAINTENANCE");
    }

    private void assertRoles(Method method, String... expectedRoles) {
        PreAuthorize authorization = method.getAnnotation(PreAuthorize.class);
        String expectedExpression = Arrays.stream(expectedRoles)
                .map(role -> "'" + role + "'")
                .collect(Collectors.joining(", ", "hasAnyRole(", ")"));

        assertThat(authorization).isNotNull();
        assertThat(authorization.value()).isEqualTo(expectedExpression);
    }

    private Method method(String name, Class<?>... parameterTypes) throws NoSuchMethodException {
        return HousekeepingController.class.getDeclaredMethod(name, parameterTypes);
    }
}
