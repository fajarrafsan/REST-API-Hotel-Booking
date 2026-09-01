package com.booking_service.booking.controller;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;

import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

class BookingAdminControllerRoleTest {

    @Test
    void frontDeskOperationsAllowAdminAndReceptionist() throws Exception {
        assertFrontDeskAccess(method("confirm", Long.class,
                com.booking_service.booking.dto.ConfirmBookingRequest.class));
        assertFrontDeskAccess(method("checkIn", Long.class,
                com.booking_service.booking.dto.CheckInRequest.class));
        assertFrontDeskAccess(method("checkOut", Long.class));
    }

    @Test
    void listingAllBookingsRemainsAdminOnly() throws Exception {
        PreAuthorize authorization = method("list", String.class).getAnnotation(PreAuthorize.class);

        assertThat(authorization).isNotNull();
        assertThat(authorization.value()).isEqualTo("hasRole('ADMIN')");
    }

    private void assertFrontDeskAccess(Method method) {
        PreAuthorize authorization = method.getAnnotation(PreAuthorize.class);

        assertThat(authorization).isNotNull();
        assertThat(authorization.value()).isEqualTo("hasAnyRole('ADMIN', 'RECEPTIONIST')");
    }

    private Method method(String name, Class<?>... parameterTypes) throws NoSuchMethodException {
        return BookingAdminController.class.getDeclaredMethod(name, parameterTypes);
    }
}
