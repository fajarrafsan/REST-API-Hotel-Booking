package com.roomly.housekeeping.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.roomly.housekeeping.dto.response.HousekeepingTaskResponse;
import com.roomly.housekeeping.event.HousekeepingEventPublisher;
import com.roomly.housekeeping.client.RoomInternalClient;
import com.roomly.housekeeping.mapper.HousekeepingTaskMapper;
import com.roomly.housekeeping.model.HousekeepingTask;
import com.roomly.housekeeping.model.Status;
import com.roomly.housekeeping.repository.HousekeepingTaskRepository;
import com.roomly.housekeeping.security.HousekeepingAccessGuard;
import com.common.security.jwt.UserPrincipal;

@ExtendWith(MockitoExtension.class)
class HousekeepingServiceImplListTest {

    @Mock
    private HousekeepingTaskRepository repository;

    @Mock
    private HousekeepingTaskMapper mapper;

    @Mock
    private RoomInternalClient roomInternalClient;

    @Mock
    private HousekeepingEventPublisher eventPublisher;

    @Mock
    private HousekeepingAccessGuard accessGuard;

    @InjectMocks
    private HousekeepingServiceImpl service;

    @Test
    void listsNewestTasksUsingAllOptionalFilters() {
        UserPrincipal admin = new UserPrincipal(1L, "admin@roomly.test", "ADMIN", null);
        HousekeepingTask newest = HousekeepingTask.builder().id(2L).build();
        HousekeepingTask older = HousekeepingTask.builder().id(1L).build();
        HousekeepingTaskResponse newestResponse = HousekeepingTaskResponse.builder().id(2L).build();
        HousekeepingTaskResponse olderResponse = HousekeepingTaskResponse.builder().id(1L).build();

        when(repository.findAllForOperations(Status.IN_PROGRESS, 7L, 11L))
                .thenReturn(List.of(newest, older));
        when(accessGuard.requireOperationalActor()).thenReturn(admin);
        when(accessGuard.resolveHotelScope(7L, admin)).thenReturn(7L);
        when(mapper.toResponse(newest)).thenReturn(newestResponse);
        when(mapper.toResponse(older)).thenReturn(olderResponse);

        List<HousekeepingTaskResponse> result = service.getTasks(Status.IN_PROGRESS, 7L, 11L);

        assertThat(result).extracting(HousekeepingTaskResponse::getId).containsExactly(2L, 1L);
        verify(repository).findAllForOperations(Status.IN_PROGRESS, 7L, 11L);
    }
}
