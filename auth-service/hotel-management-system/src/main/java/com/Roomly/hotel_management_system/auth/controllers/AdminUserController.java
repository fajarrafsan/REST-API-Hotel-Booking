package com.Roomly.hotel_management_system.auth.controllers;

import com.Roomly.hotel_management_system.auth.dto.request.CreateStaffRequestDto;
import com.Roomly.hotel_management_system.auth.dto.response.StaffResponseDto;
import com.Roomly.hotel_management_system.auth.services.auth.inter.AuthService;
import com.Roomly.hotel_management_system.common.response.ApiResponse;
import com.Roomly.hotel_management_system.common.response.ResponseFactory;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/staff")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Slf4j
public class AdminUserController {

    private final AuthService authService;

    @PostMapping
    public ResponseEntity<ApiResponse<StaffResponseDto>> createStaff(
            @Valid @RequestBody CreateStaffRequestDto request) {
        log.info("[AdminUserController] REST request to create staff: {}", request.getEmail());
        StaffResponseDto response = authService.createStaff(request);
        return ResponseFactory.created("Staff created successfully", response);
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<StaffResponseDto>>> listStaff() {
        log.info("[AdminUserController] REST request to list all staff");
        List<StaffResponseDto> response = authService.listStaff();
        return ResponseFactory.ok("Staff members retrieved successfully", response);
    }

    @PatchMapping("/{id}/deactivate")
    public ResponseEntity<ApiResponse<StaffResponseDto>> deactivateStaff(@PathVariable Long id) {
        log.info("[AdminUserController] REST request to deactivate staff ID: {}", id);
        StaffResponseDto response = authService.deactivateStaff(id);
        return ResponseFactory.ok("Staff member deactivated successfully", response);
    }
}
