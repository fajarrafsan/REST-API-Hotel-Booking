package com.room_service.room.seeder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import com.room_service.room.model.room.Room;
import com.room_service.room.model.room.RoomStatus;
import com.room_service.room.model.roomUnit.RoomUnit;
import com.room_service.room.model.roomUnit.RoomUnitStatus;
import com.room_service.room.model.room_availability.RoomAvailability;
import com.room_service.room.model.room_availability.RoomAvailabilityStatus;
import com.room_service.room.model.room_image.RoomImage;
import com.room_service.room.repository.RoomAvailabilityRepository;
import com.room_service.room.repository.RoomImageRepository;
import com.room_service.room.repository.RoomRepository;
import com.room_service.room.repository.RoomUnitRepository;

class RoomCatalogSeederTest {

    @Test
    void unknownActiveHotelReceivesFourDeterministicRoomTypes() throws Exception {
        RoomRepository roomRepository = mock(RoomRepository.class);
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        when(jdbcTemplate.queryForList(anyString())).thenReturn(List.of(Map.of(
                "id", 31L,
                "name", "Nusantara Bay Hotel",
                "star_rating", 4)));

        new RoomSeeder(roomRepository, jdbcTemplate).run();

        ArgumentCaptor<Iterable<Room>> captor = iterableCaptor();
        verify(roomRepository).saveAll(captor.capture());
        List<Room> rooms = toList(captor.getValue());

        assertThat(rooms).hasSize(4);
        assertThat(rooms).extracting(Room::getRoomName)
                .containsExactly("Standard Room", "Deluxe Room", "Executive Room", "Family Suite");
        assertThat(rooms).allSatisfy(room -> {
            assertThat(room.getHotelId()).isEqualTo(31L);
            assertThat(room.getStatus()).isEqualTo(RoomStatus.ACTIVE);
            assertThat(room.getBasePrice()).isPositive();
            assertThat(room.getDescription()).contains("Nusantara Bay Hotel");
        });
        verify(jdbcTemplate).queryForList(contains("WHERE status = 'ACTIVE'"));
    }

    @Test
    void roomSeederDoesNotDuplicateAnExistingGenericCatalog() throws Exception {
        RoomRepository roomRepository = mock(RoomRepository.class);
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        when(jdbcTemplate.queryForList(anyString())).thenReturn(List.of(Map.of(
                "id", 31L,
                "name", "Nusantara Bay Hotel",
                "star_rating", 4)));
        when(roomRepository.existsByHotelIdAndRoomNameIgnoreCaseAndStatusNot(
                anyLong(), anyString(), any(RoomStatus.class))).thenReturn(true);

        new RoomSeeder(roomRepository, jdbcTemplate).run();

        verify(roomRepository, never()).saveAll(any());
    }

    @Test
    void genericRoomTypesReceivePhysicalUnitsAndDeletedNumbersAreNotReinserted() throws Exception {
        RoomRepository roomRepository = mock(RoomRepository.class);
        RoomUnitRepository unitRepository = mock(RoomUnitRepository.class);
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        List<Room> rooms = List.of(
                room(101L, "Standard Room"),
                room(102L, "Deluxe Room"),
                room(103L, "Executive Room"),
                room(104L, "Family Suite"));
        when(jdbcTemplate.queryForList(anyString())).thenReturn(rooms.stream()
                .map(room -> Map.<String, Object>of(
                        "id", room.getId(),
                        "room_name", room.getRoomName(),
                        "hotel_id", room.getHotelId()))
                .toList());
        when(roomRepository.findById(anyLong())).thenAnswer(invocation -> rooms.stream()
                .filter(room -> room.getId().equals(invocation.getArgument(0)))
                .findFirst());

        new RoomUnitSeeder(unitRepository, roomRepository, jdbcTemplate).run();

        ArgumentCaptor<Iterable<RoomUnit>> captor = iterableCaptor();
        verify(unitRepository).saveAll(captor.capture());
        List<RoomUnit> units = toList(captor.getValue());
        Map<Long, Long> countByRoom = units.stream().collect(Collectors.groupingBy(
                unit -> unit.getRoom().getId(), Collectors.counting()));
        assertThat(countByRoom).containsExactlyInAnyOrderEntriesOf(Map.of(
                101L, 10L,
                102L, 10L,
                103L, 10L,
                104L, 4L));

        RoomUnitRepository existingUnitRepository = mock(RoomUnitRepository.class);
        when(existingUnitRepository.existsByRoom_IdAndRoomNumberIgnoreCase(anyLong(), anyString()))
                .thenReturn(true);
        new RoomUnitSeeder(existingUnitRepository, roomRepository, jdbcTemplate).run();
        verify(existingUnitRepository, never()).saveAll(any());
    }

    @Test
    void genericRoomTypesReceiveTwoLocalImagesAndExistingGalleriesArePreserved() throws Exception {
        RoomRepository roomRepository = mock(RoomRepository.class);
        RoomImageRepository imageRepository = mock(RoomImageRepository.class);
        List<Room> rooms = List.of(
                room(101L, "Standard Room"),
                room(102L, "Deluxe Room"),
                room(103L, "Executive Room"),
                room(104L, "Family Suite"));
        when(roomRepository.findAll()).thenReturn(rooms);

        new RoomImageSeeder(imageRepository, roomRepository).run();

        ArgumentCaptor<Iterable<RoomImage>> captor = iterableCaptor();
        verify(imageRepository).saveAll(captor.capture());
        List<RoomImage> images = toList(captor.getValue());
        assertThat(images).hasSize(8);
        assertThat(images).allSatisfy(image -> assertThat(image.getImageUrl())
                .startsWith("/images/seed/rooms/")
                .endsWith(".jpg"));
        assertThat(images).filteredOn(RoomImage::getIsPrimary).hasSize(4);

        RoomImageRepository populatedRepository = mock(RoomImageRepository.class);
        when(populatedRepository.countByRoom_Id(anyLong())).thenReturn(2L);
        new RoomImageSeeder(populatedRepository, roomRepository).run();
        verify(populatedRepository, never()).saveAll(any());
    }

    @Test
    void availabilitySeederCreatesAFull365DayWindowFromUnitInventory() throws Exception {
        RoomRepository roomRepository = mock(RoomRepository.class);
        RoomUnitRepository unitRepository = mock(RoomUnitRepository.class);
        RoomAvailabilityRepository availabilityRepository = mock(RoomAvailabilityRepository.class);
        Room room = room(101L, "Standard Room");
        when(roomRepository.findAll()).thenReturn(List.of(room));
        when(unitRepository.countByRoom_IdAndStatusNot(101L, RoomUnitStatus.DELETED)).thenReturn(10L);
        when(unitRepository.countByRoom_IdAndStatusIn(anyLong(), any())).thenReturn(1L);
        when(availabilityRepository.findByRoom_IdAndAvailabilityDateBetweenOrderByAvailabilityDateAsc(
                anyLong(), any(LocalDate.class), any(LocalDate.class))).thenReturn(List.of());
        RoomAvailabilitySeeder seeder = new RoomAvailabilitySeeder(
                availabilityRepository, unitRepository, roomRepository);
        ReflectionTestUtils.setField(seeder, "seedDays", 365);

        seeder.run();

        ArgumentCaptor<Iterable<RoomAvailability>> captor = iterableCaptor();
        verify(availabilityRepository).saveAll(captor.capture());
        List<RoomAvailability> availability = toList(captor.getValue());
        assertThat(availability).hasSize(365);
        assertThat(availability.getFirst().getAvailabilityDate()).isEqualTo(LocalDate.now());
        assertThat(availability.getLast().getAvailabilityDate()).isEqualTo(LocalDate.now().plusDays(364));
        assertThat(availability).allSatisfy(day -> {
            assertThat(day.getTotalInventory()).isEqualTo(10);
            assertThat(day.getAvailableInventory()).isEqualTo(9);
            assertThat(day.getMaintenanceInventory()).isEqualTo(1);
            assertThat(day.getReservedInventory()).isZero();
            assertThat(day.getStatus()).isEqualTo(RoomAvailabilityStatus.AVAILABLE);
        });
    }

    private static Room room(Long id, String name) {
        return Room.builder()
                .id(id)
                .hotelId(31L)
                .roomName(name)
                .status(RoomStatus.ACTIVE)
                .build();
    }

    private static <T> List<T> toList(Iterable<T> values) {
        return StreamSupport.stream(values.spliterator(), false).toList();
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    private static <T> ArgumentCaptor<Iterable<T>> iterableCaptor() {
        return (ArgumentCaptor) ArgumentCaptor.forClass(Iterable.class);
    }
}
