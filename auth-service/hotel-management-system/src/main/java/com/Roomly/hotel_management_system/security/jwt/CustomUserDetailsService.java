package com.Roomly.hotel_management_system.security.jwt;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.Roomly.hotel_management_system.common.constant.MessageConstants;
import com.Roomly.hotel_management_system.user.models.User;
import com.Roomly.hotel_management_system.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {
    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        log.debug("[Auth] Loading user details for email: {}", email);

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> {
                    // WARN sangat penting di sini untuk mendeteksi potensi serangan atau salah
                    // ketik email
                    log.warn("[Auth] Load user failed. Email not found: {}", email);
                    return new UsernameNotFoundException(MessageConstants.USER_NOT_FOUND);
                });

        log.debug("[Auth] User details successfully loaded for ID: {}", user.getId());
        return new CustomUserDetails(user);
    }
}
