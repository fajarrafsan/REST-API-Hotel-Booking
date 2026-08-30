package com.Roomly.hotel_management_system.auth.dto.request;

import java.util.EnumSet;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.Roomly.hotel_management_system.user.models.Role;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateStaffRequestDto {

    private static final Set<Role> HOTEL_SCOPED_ROLES = EnumSet.of(
            Role.RECEPTIONIST,
            Role.HOUSEKEEPING,
            Role.MAINTENANCE);

    @NotBlank(message = "Full name is required")
    @Size(max = 100)
    private String fullName;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    @Size(max = 100)
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 6, message = "Password must be at least 6 characters")
    private String password;

    @NotNull(message = "Role is required")
    private Role role;

    @Positive(message = "Hotel ID must be positive")
    private Long hotelId;

    @JsonIgnore
    @AssertTrue(message = "Hotel ID is required for operational staff roles")
    public boolean isHotelAssignmentValid() {
        return role == null || !HOTEL_SCOPED_ROLES.contains(role) || hotelId != null;
    }
}
