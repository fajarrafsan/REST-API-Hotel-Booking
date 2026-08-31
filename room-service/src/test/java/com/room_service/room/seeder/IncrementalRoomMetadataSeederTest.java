package com.room_service.room.seeder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.StreamSupport;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.JdbcTemplate;

import com.room_service.room.model.amenity.Amenity;
import com.room_service.room.model.room.Room;
import com.room_service.room.model.room.RoomStatus;
import com.room_service.room.model.room_amenity.RoomAmenity;
import com.room_service.room.model.room_composition.RoomComposition;
import com.room_service.room.model.room_policy.RoomPolicy;
import com.room_service.room.model.room_price.RoomPrice;
import com.room_service.room.repository.AmenityRepository;
import com.room_service.room.repository.RoomAmenityRepository;
import com.room_service.room.repository.RoomCompositionRepository;
import com.room_service.room.repository.RoomPolicyRepository;
import com.room_service.room.repository.RoomPriceRepository;
import com.room_service.room.repository.RoomRepository;

class IncrementalRoomMetadataSeederTest {

    @Test
    void metadataSeedersPopulateOnlyRoomsWithoutTheirOwnRows() throws Exception {
        Room existingRoom = room(101L);
        Room newRoom = room(102L);
        RoomRepository roomRepository = mock(RoomRepository.class);
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        when(jdbcTemplate.queryForList(anyString())).thenReturn(List.of(
                row(existingRoom), row(newRoom)));
        when(roomRepository.findById(101L)).thenReturn(Optional.of(existingRoom));
        when(roomRepository.findById(102L)).thenReturn(Optional.of(newRoom));

        RoomCompositionRepository compositionRepository = mock(RoomCompositionRepository.class);
        when(compositionRepository.existsByRoom_Id(101L)).thenReturn(true);
        new RoomCompositionSeeder(compositionRepository, roomRepository, jdbcTemplate).run();

        ArgumentCaptor<Iterable<RoomComposition>> compositionCaptor = iterableCaptor();
        verify(compositionRepository).saveAll(compositionCaptor.capture());
        List<RoomComposition> compositions = toList(compositionCaptor.getValue());
        assertThat(compositions).hasSize(5);
        assertThat(compositions).allSatisfy(item -> assertThat(item.getRoom().getId()).isEqualTo(102L));

        RoomPriceRepository priceRepository = mock(RoomPriceRepository.class);
        when(priceRepository.existsByRoom_Id(101L)).thenReturn(true);
        new RoomPriceSeeder(priceRepository, roomRepository, jdbcTemplate).run();

        ArgumentCaptor<Iterable<RoomPrice>> priceCaptor = iterableCaptor();
        verify(priceRepository).saveAll(priceCaptor.capture());
        List<RoomPrice> prices = toList(priceCaptor.getValue());
        assertThat(prices).hasSize(3);
        assertThat(prices).allSatisfy(item -> assertThat(item.getRoom().getId()).isEqualTo(102L));

        RoomPolicyRepository policyRepository = mock(RoomPolicyRepository.class);
        when(policyRepository.existsByRoom_Id(101L)).thenReturn(true);
        new RoomPolicySeeder(policyRepository, roomRepository, jdbcTemplate).run();

        ArgumentCaptor<Iterable<RoomPolicy>> policyCaptor = iterableCaptor();
        verify(policyRepository).saveAll(policyCaptor.capture());
        List<RoomPolicy> policies = toList(policyCaptor.getValue());
        assertThat(policies).hasSize(5);
        assertThat(policies).allSatisfy(item -> assertThat(item.getRoom().getId()).isEqualTo(102L));
    }

    @Test
    void amenitySeederAddsMissingRelationsEvenWhenOtherRoomsAlreadyHaveAmenities() throws Exception {
        Room newRoom = room(102L);
        RoomRepository roomRepository = mock(RoomRepository.class);
        RoomAmenityRepository roomAmenityRepository = mock(RoomAmenityRepository.class);
        AmenityRepository amenityRepository = mock(AmenityRepository.class);
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);

        when(jdbcTemplate.queryForList(anyString())).thenReturn(List.of(Map.of(
                "id", 102L,
                "room_name", "Standard Room")));
        when(roomRepository.findById(102L)).thenReturn(Optional.of(newRoom));
        when(roomAmenityRepository.count()).thenReturn(99L);
        when(amenityRepository.findByNameIgnoreCase(anyString())).thenAnswer(invocation -> {
            String name = invocation.getArgument(0);
            return Optional.of(Amenity.builder()
                    .id((long) Integer.toUnsignedLong(name.hashCode()))
                    .name(name)
                    .build());
        });

        new RoomAmenitySeeder(
                roomAmenityRepository, roomRepository, amenityRepository, jdbcTemplate).run();

        ArgumentCaptor<Iterable<RoomAmenity>> captor = iterableCaptor();
        verify(roomAmenityRepository).saveAll(captor.capture());
        List<RoomAmenity> amenities = toList(captor.getValue());
        assertThat(amenities).hasSize(10);
        assertThat(amenities).allSatisfy(item -> assertThat(item.getRoom().getId()).isEqualTo(102L));
        verify(roomAmenityRepository, never()).count();
    }

    private static Room room(Long id) {
        return Room.builder()
                .id(id)
                .hotelId(31L)
                .roomName("Standard Room")
                .basePrice(new BigDecimal("850000"))
                .capacityAdult(2)
                .totalBeds(2)
                .status(RoomStatus.ACTIVE)
                .build();
    }

    private static Map<String, Object> row(Room room) {
        return Map.of(
                "id", room.getId(),
                "room_name", room.getRoomName(),
                "capacity_adult", room.getCapacityAdult(),
                "total_beds", room.getTotalBeds(),
                "base_price", room.getBasePrice());
    }

    private static <T> List<T> toList(Iterable<T> values) {
        return StreamSupport.stream(values.spliterator(), false).toList();
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    private static <T> ArgumentCaptor<Iterable<T>> iterableCaptor() {
        return (ArgumentCaptor) ArgumentCaptor.forClass(Iterable.class);
    }
}
