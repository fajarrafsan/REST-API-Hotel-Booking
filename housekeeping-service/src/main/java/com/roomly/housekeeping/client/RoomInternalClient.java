package com.roomly.housekeeping.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "room-service", path = "/api/internal/rooms/units")
public interface RoomInternalClient {

    @PutMapping("/{unitId}/status")
    void updateUnitStatus(@PathVariable("unitId") Long unitId, @RequestParam("status") String status);
}
