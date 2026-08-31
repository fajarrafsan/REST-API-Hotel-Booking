package com.room_service.room.service.room_unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.room_service.event.RoomEventPublisher;
import com.room_service.exception.BadRequestException;
import com.room_service.redis.RoomRedisService;
import com.room_service.room.client.HousekeepingClient;
import com.room_service.room.mapper.RoomUnitMapper;
import com.room_service.room.model.room.Room;
import com.room_service.room.model.room.RoomStatus;
import com.room_service.room.model.roomUnit.RoomUnit;
import com.room_service.room.model.roomUnit.RoomUnitStatus;
import com.room_service.room.repository.RoomRepository;
import com.room_service.room.repository.RoomUnitRepository;
import com.room_service.room.service.room_availability.RoomAvailabilityService;

class RoomUnitLifecycleInvariantTest {

    private final RoomRepository roomRepository = mock(RoomRepository.class);
    private final RoomUnitRepository roomUnitRepository = mock(RoomUnitRepository.class);
    private final RoomAvailabilityService availabilityService = mock(RoomAvailabilityService.class);
    private final RoomRedisService roomRedisService = mock(RoomRedisService.class);
    private final HousekeepingClient housekeepingClient = mock(HousekeepingClient.class);
    private final RoomEventPublisher eventPublisher = mock(RoomEventPublisher.class);

    private final RoomUnitServiceImpl service = new RoomUnitServiceImpl(
            roomRepository,
            roomUnitRepository,
            new RoomUnitMapper(),
            availabilityService,
            roomRedisService,
            housekeepingClient,
            eventPublisher);

    @Test
    void checkInOnlyTransitionsAnAvailableUnit() {
        RoomUnit unit = roomUnit(RoomUnitStatus.MAINTENANCE);
        when(roomUnitRepository.findByIdForUpdate(unit.getId())).thenReturn(Optional.of(unit));

        assertThatThrownBy(() -> service.markAsOccupied(unit.getId()))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("not available");

        assertThat(unit.getStatus()).isEqualTo(RoomUnitStatus.MAINTENANCE);
        verify(roomUnitRepository, never()).saveAndFlush(any());
    }

    @Test
    void checkInLocksAndOccupiesAvailableUnit() {
        RoomUnit unit = roomUnit(RoomUnitStatus.AVAILABLE);
        when(roomUnitRepository.findByIdForUpdate(unit.getId())).thenReturn(Optional.of(unit));
        when(roomUnitRepository.saveAndFlush(unit)).thenReturn(unit);

        service.markAsOccupied(unit.getId());

        assertThat(unit.getStatus()).isEqualTo(RoomUnitStatus.OCCUPIED);
        verify(availabilityService).recalculateAvailabilityByRoomId(unit.getRoom().getId());
    }

    @Test
    void checkOutOnlyTransitionsAnOccupiedUnit() {
        RoomUnit unit = roomUnit(RoomUnitStatus.AVAILABLE);
        when(roomUnitRepository.findByIdForUpdate(unit.getId())).thenReturn(Optional.of(unit));

        assertThatThrownBy(() -> service.checkoutRoomUnit(unit.getId(), 50L))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("occupied");

        assertThat(unit.getStatus()).isEqualTo(RoomUnitStatus.AVAILABLE);
        verify(housekeepingClient, never()).createAutoTask(any());
    }

    @Test
    void checkOutMarksOccupiedUnitDirtyAndCreatesHousekeepingTask() {
        RoomUnit unit = roomUnit(RoomUnitStatus.OCCUPIED);
        when(roomUnitRepository.findByIdForUpdate(unit.getId())).thenReturn(Optional.of(unit));
        when(roomUnitRepository.saveAndFlush(unit)).thenReturn(unit);

        service.checkoutRoomUnit(unit.getId(), 50L);

        assertThat(unit.getStatus()).isEqualTo(RoomUnitStatus.DIRTY);
        verify(housekeepingClient).createAutoTask(any());
        verify(availabilityService).recalculateAvailabilityByRoomId(unit.getRoom().getId());
    }

    private RoomUnit roomUnit(RoomUnitStatus status) {
        Room room = Room.builder()
                .id(30L)
                .hotelId(20L)
                .roomName("Deluxe")
                .status(RoomStatus.ACTIVE)
                .build();
        return RoomUnit.builder()
                .id(40L)
                .room(room)
                .roomNumber("301")
                .status(status)
                .build();
    }
}
