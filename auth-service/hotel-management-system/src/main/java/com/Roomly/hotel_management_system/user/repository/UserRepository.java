package com.Roomly.hotel_management_system.user.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.Roomly.hotel_management_system.user.models.Role;
import com.Roomly.hotel_management_system.user.models.User;
import com.Roomly.hotel_management_system.user.models.UserStatus;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByRole(Role role);

    List<User> findByHotelIdAndRoleAndStatus(Long hotelId, Role role, UserStatus status);

    List<User> findByRoleAndStatus(Role role, UserStatus status);
}
