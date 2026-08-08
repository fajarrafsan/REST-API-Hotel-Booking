package com.Roomly.hotel_management_system.auth.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnore;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginResultDto {
    
    private boolean otpRequired;
    private String message;
    
    private AuthResponseDto user;

    @JsonIgnore
    private String accessToken;

    @JsonIgnore
    private String refreshToken;
    
}
