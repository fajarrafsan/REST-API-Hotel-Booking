package com.Roomly.hotel_management_system.auth.dto.request;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.Roomly.hotel_management_system.user.models.Role;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

class CreateStaffRequestDtoValidationTest {

    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    void adminMayBeCreatedWithoutHotelAssignment() {
        Set<ConstraintViolation<CreateStaffRequestDto>> violations = validator.validate(validRequest(Role.ADMIN, null));

        assertThat(violations).isEmpty();
    }

    @ParameterizedTest
    @MethodSource("hotelScopedRoles")
    void operationalStaffRequiresHotelAssignment(Role role) {
        Set<ConstraintViolation<CreateStaffRequestDto>> violations = validator.validate(validRequest(role, null));

        assertThat(violations)
                .extracting(ConstraintViolation::getMessage)
                .containsExactly("Hotel ID is required for operational staff roles");
    }

    @ParameterizedTest
    @MethodSource("hotelScopedRoles")
    void operationalStaffAcceptsPositiveHotelAssignment(Role role) {
        Set<ConstraintViolation<CreateStaffRequestDto>> violations = validator.validate(validRequest(role, 42L));

        assertThat(violations).isEmpty();
    }

    @Test
    void providedHotelAssignmentMustBePositive() {
        Set<ConstraintViolation<CreateStaffRequestDto>> violations = validator.validate(validRequest(Role.ADMIN, 0L));

        assertThat(violations)
                .extracting(ConstraintViolation::getMessage)
                .containsExactly("Hotel ID must be positive");
    }

    private static Stream<Role> hotelScopedRoles() {
        return Stream.of(Role.RECEPTIONIST, Role.HOUSEKEEPING, Role.MAINTENANCE);
    }

    private CreateStaffRequestDto validRequest(Role role, Long hotelId) {
        return CreateStaffRequestDto.builder()
                .fullName("Roomly Staff")
                .email("staff@roomly.test")
                .password("secret123")
                .role(role)
                .hotelId(hotelId)
                .build();
    }
}
