package com.room_service.room.client;

import com.room_service.room.client.dto.CreateHousekeepingTaskRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "housekeeping-service", path = "/api/internal/housekeeping")
public interface HousekeepingClient {
    
    @PostMapping("/tasks")
    void createAutoTask(@RequestBody CreateHousekeepingTaskRequest request);
}
