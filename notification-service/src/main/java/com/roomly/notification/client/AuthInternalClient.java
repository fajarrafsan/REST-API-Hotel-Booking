package com.roomly.notification.client;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import com.roomly.notification.client.dto.InternalUserResponse;

@FeignClient(name = "auth-service", path = "/api/internal/users")
public interface AuthInternalClient {

    @GetMapping("/{id}")
    InternalUserResponse getById(@PathVariable("id") Long id);

    @GetMapping
    List<InternalUserResponse> findByHotelAndRole(
            @RequestParam(name = "hotelId", required = false) Long hotelId,
            @RequestParam("role") String role);
}
