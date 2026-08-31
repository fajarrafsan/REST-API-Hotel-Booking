package com.roomly.housekeeping.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.roomly.housekeeping.client.dto.InternalUserResponse;

@FeignClient(name = "auth-service", path = "/api/internal/users")
public interface AuthInternalClient {

    @GetMapping("/{userId}")
    InternalUserResponse getUserById(@PathVariable("userId") Long userId);
}
