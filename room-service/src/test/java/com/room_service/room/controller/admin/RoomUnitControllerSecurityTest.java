package com.room_service.room.controller.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.lang.reflect.Method;

import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

class RoomUnitControllerSecurityTest {

    @Test
    void roomUnitListCanBeReadByAdminAndReceptionist() throws Exception {
        Method method = RoomUnitController.class.getDeclaredMethod("getUnitsByRoomId", Long.class);
        PreAuthorize rule = method.getAnnotation(PreAuthorize.class);

        assertNotNull(rule);
        assertEquals("hasAnyRole('ADMIN', 'RECEPTIONIST')", rule.value());
    }
}
