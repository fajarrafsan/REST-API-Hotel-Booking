package com.Roomly.hotel_management_system.auth.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GoogleLoginRequestDto {

    @NotBlank(message = "Google ID Token is required")
    private String idToken;
}
