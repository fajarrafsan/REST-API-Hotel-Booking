package com.roomly.housekeeping.service.impl;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.common.security.jwt.UserPrincipal;
import com.roomly.housekeeping.client.AuthInternalClient;
import com.roomly.housekeeping.client.RoomInternalClient;
import com.roomly.housekeeping.client.dto.InternalUserResponse;
import com.roomly.housekeeping.dto.request.CreateHousekeepingTaskRequest;
import com.roomly.housekeeping.dto.request.UpdateHousekeepingTaskRequest;
import com.roomly.housekeeping.event.HousekeepingEventPublisher;
import com.roomly.housekeeping.exception.BadRequestException;
import com.roomly.housekeeping.mapper.HousekeepingTaskMapper;
import com.roomly.housekeeping.model.HousekeepingTask;
import com.roomly.housekeeping.model.Status;
import com.roomly.housekeeping.repository.HousekeepingTaskRepository;
import com.roomly.housekeeping.security.HousekeepingAccessGuard;

@ExtendWith(MockitoExtension.class)
class HousekeepingServiceImplSecurityTest {

    @Mock HousekeepingTaskRepository repository;
    @Mock HousekeepingTaskMapper mapper;
    @Mock RoomInternalClient roomInternalClient;
    @Mock AuthInternalClient authInternalClient;
    @Mock HousekeepingEventPublisher eventPublisher;
    @Mock HousekeepingAccessGuard accessGuard;
    @InjectMocks HousekeepingServiceImpl service;

    @Test
    void createRejectsRoomUnitFromDifferentHotel() {
        UserPrincipal receptionist = new UserPrincipal(4L, "frontdesk@roomly.test", "RECEPTIONIST", 42L);
        CreateHousekeepingTaskRequest request = CreateHousekeepingTaskRequest.builder()
                .roomUnitId(88L)
                .hotelId(42L)
                .build();
        when(accessGuard.requireOperationalActor()).thenReturn(receptionist);
        when(accessGuard.resolveHotelScope(42L, receptionist)).thenReturn(42L);
        when(roomInternalClient.getUnitHotelId(88L)).thenReturn(77L);

        assertThatThrownBy(() -> service.createTask(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("does not belong");
    }

    @Test
    void genericUpdateCannotBypassLifecycleStatusActions() {
        UserPrincipal admin = new UserPrincipal(1L, "admin@roomly.test", "ADMIN", null);
        HousekeepingTask task = HousekeepingTask.builder().id(5L).hotelId(42L).status(Status.PENDING).build();
        when(repository.findById(5L)).thenReturn(java.util.Optional.of(task));
        when(accessGuard.requireOperationalActor()).thenReturn(admin);

        UpdateHousekeepingTaskRequest request = UpdateHousekeepingTaskRequest.builder()
                .status(Status.DONE)
                .build();

        assertThatThrownBy(() -> service.updateTask(5L, request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("start, complete, or cancel");
    }

    @Test
    void createRejectsAssigneeFromDifferentHotel() {
        UserPrincipal receptionist = new UserPrincipal(4L, "frontdesk@roomly.test", "RECEPTIONIST", 42L);
        CreateHousekeepingTaskRequest request = CreateHousekeepingTaskRequest.builder()
                .roomUnitId(88L)
                .hotelId(42L)
                .assignedToUserId(9L)
                .build();
        when(accessGuard.requireOperationalActor()).thenReturn(receptionist);
        when(accessGuard.resolveHotelScope(42L, receptionist)).thenReturn(42L);
        when(roomInternalClient.getUnitHotelId(88L)).thenReturn(42L);
        when(authInternalClient.getUserById(9L)).thenReturn(InternalUserResponse.builder()
                .id(9L)
                .role("HOUSEKEEPING")
                .status("ACTIVE")
                .hotelId(77L)
                .build());

        assertThatThrownBy(() -> service.createTask(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("does not belong");
    }

    @Test
    void updateRejectsInactiveAssignee() {
        UserPrincipal admin = new UserPrincipal(1L, "admin@roomly.test", "ADMIN", null);
        HousekeepingTask task = HousekeepingTask.builder()
                .id(5L)
                .hotelId(42L)
                .status(Status.PENDING)
                .build();
        when(repository.findById(5L)).thenReturn(java.util.Optional.of(task));
        when(accessGuard.requireOperationalActor()).thenReturn(admin);
        when(authInternalClient.getUserById(9L)).thenReturn(InternalUserResponse.builder()
                .id(9L)
                .role("HOUSEKEEPING")
                .status("INACTIVE")
                .hotelId(42L)
                .build());

        assertThatThrownBy(() -> service.updateTask(5L,
                UpdateHousekeepingTaskRequest.builder().assignedToUserId(9L).build()))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("not active");
    }

    @Test
    void startRejectsAdminAssigneeFromDifferentHotel() {
        UserPrincipal admin = new UserPrincipal(1L, "admin@roomly.test", "ADMIN", null);
        HousekeepingTask task = HousekeepingTask.builder()
                .id(5L)
                .roomUnitId(88L)
                .hotelId(42L)
                .status(Status.PENDING)
                .build();
        when(repository.findById(5L)).thenReturn(java.util.Optional.of(task));
        when(accessGuard.requireOperationalActor()).thenReturn(admin);
        when(accessGuard.resolveStartAssignee(task, 9L, admin)).thenReturn(9L);
        when(roomInternalClient.getUnitHotelId(88L)).thenReturn(42L);
        when(authInternalClient.getUserById(9L)).thenReturn(InternalUserResponse.builder()
                .id(9L)
                .role("HOUSEKEEPING")
                .status("ACTIVE")
                .hotelId(77L)
                .build());

        assertThatThrownBy(() -> service.startTask(5L, 9L))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("does not belong");

        verify(repository, never()).save(any());
        verify(roomInternalClient, never()).updateUnitStatus(any(), any());
    }

    @Test
    void cancelRejectsInProgressTaskSoUnitCannotRemainCleaningWithoutATask() {
        UserPrincipal receptionist = new UserPrincipal(4L, "frontdesk@roomly.test", "RECEPTIONIST", 42L);
        HousekeepingTask task = HousekeepingTask.builder()
                .id(5L)
                .roomUnitId(88L)
                .hotelId(42L)
                .status(Status.IN_PROGRESS)
                .build();
        when(repository.findById(5L)).thenReturn(java.util.Optional.of(task));
        when(accessGuard.requireOperationalActor()).thenReturn(receptionist);

        assertThatThrownBy(() -> service.cancelTask(5L))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Only pending tasks");

        verify(repository, never()).save(any());
    }
}
