package com.Roomly.hotel_management_system.security.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.Roomly.hotel_management_system.user.models.Role;
import com.Roomly.hotel_management_system.user.models.User;
import com.Roomly.hotel_management_system.user.models.UserStatus;
import com.Roomly.hotel_management_system.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
public class AdminSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final Environment environment;

    @SuppressWarnings("null")
    @Override
    public void run(String... args) {
        seedAdmin();
        seedStaff();
    }

    private void seedAdmin() {
        boolean adminExists = userRepository.existsByRole(Role.ADMIN);
        if (adminExists) {
            return;
        }

        String fullName = environment.getProperty("app.admin.full-name", "Default Admin");
        String email = environment.getProperty("app.admin.email", "fajar.rafsan02@gmail.com");
        String password = environment.getProperty("app.admin.password", "Admin@123");

        User admin = User.builder()
                .fullName(fullName)
                .email(email)
                .password(passwordEncoder.encode(password))
                .role(Role.ADMIN)
                .status(UserStatus.ACTIVE)
                .build();

        userRepository.save(admin);
        log.info("Default admin seeded: {}", email);
    }

    private void seedStaff() {
        boolean staffExists = userRepository.existsByRole(Role.HOUSEKEEPING);
        if (staffExists) {
            return;
        }

        User staff = User.builder()
                .fullName("Default Housekeeper")
                .email("housekeeper@roomly.com")
                .password(passwordEncoder.encode("Staff@123"))
                .role(Role.HOUSEKEEPING)
                .hotelId(1L)
                .status(UserStatus.ACTIVE)
                .build();

        userRepository.save(staff);
        log.info("Default housekeeping staff seeded: housekeeper@roomly.com");
    }
}