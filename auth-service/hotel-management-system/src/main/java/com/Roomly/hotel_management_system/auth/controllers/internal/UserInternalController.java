package com.Roomly.hotel_management_system.auth.controllers.internal;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.Roomly.hotel_management_system.auth.dto.response.InternalUserResponseDto;
import com.Roomly.hotel_management_system.user.models.Role;
import com.Roomly.hotel_management_system.user.models.User;
import com.Roomly.hotel_management_system.user.models.UserStatus;
import com.Roomly.hotel_management_system.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Service-to-service user lookup. Guarded by the X-Internal-Token header, so it
 * returns the raw DTO instead of the public ApiResponse envelope.
 */
@Slf4j
@RestController
@RequestMapping("/api/internal/users")
@RequiredArgsConstructor
public class UserInternalController {

    private final UserRepository userRepository;

    @GetMapping("/{id}")
    public ResponseEntity<InternalUserResponseDto> getById(@PathVariable Long id) {
        return userRepository.findById(id)
                .map(user -> ResponseEntity.ok(toDto(user)))
                .orElseGet(() -> {
                    log.warn("[UserInternalController] User {} not found", id);
                    return ResponseEntity.notFound().build();
                });
    }

    @GetMapping
    public ResponseEntity<List<InternalUserResponseDto>> findByHotelAndRole(
            @RequestParam(required = false) Long hotelId,
            @RequestParam Role role) {
        List<User> users = hotelId == null
                ? userRepository.findByRoleAndStatus(role, UserStatus.ACTIVE)
                : userRepository.findByHotelIdAndRoleAndStatus(hotelId, role, UserStatus.ACTIVE);

        log.info("[UserInternalController] Found {} active {} user(s) for hotel {}", users.size(), role, hotelId);
        return ResponseEntity.ok(users.stream().map(this::toDto).toList());
    }

    private InternalUserResponseDto toDto(User user) {
        return InternalUserResponseDto.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .role(user.getRole())
                .hotelId(user.getHotelId())
                .status(user.getStatus())
                .build();
    }
}
