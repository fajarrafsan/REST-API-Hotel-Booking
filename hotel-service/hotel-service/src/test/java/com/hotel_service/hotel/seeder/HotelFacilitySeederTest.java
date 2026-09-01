package com.hotel_service.hotel.seeder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.StreamSupport;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.hotel_service.hotel.models.Facility;
import com.hotel_service.hotel.models.Hotel;
import com.hotel_service.hotel.models.HotelFacility;
import com.hotel_service.hotel.models.HotelStatus;
import com.hotel_service.hotel.repository.FacilityRepository;
import com.hotel_service.hotel.repository.HotelFacilityRepository;
import com.hotel_service.hotel.repository.HotelRepository;

class HotelFacilitySeederTest {

    @Test
    void activeHotelOutsideCuratedCatalogReceivesDefaultFacilitiesIncrementally() throws Exception {
        Hotel hotel = Hotel.builder()
                .id(31L)
                .name("Hotel Arunika Bandung")
                .status(HotelStatus.ACTIVE)
                .build();
        HotelRepository hotelRepository = mock(HotelRepository.class);
        FacilityRepository facilityRepository = mock(FacilityRepository.class);
        HotelFacilityRepository hotelFacilityRepository = mock(HotelFacilityRepository.class);
        AtomicLong facilityId = new AtomicLong();

        when(hotelRepository.findAll()).thenReturn(List.of(hotel));
        when(hotelRepository.findByName(anyString())).thenAnswer(invocation ->
                hotel.getName().equals(invocation.getArgument(0))
                        ? Optional.of(hotel)
                        : Optional.empty());
        when(facilityRepository.findByNameIgnoreCase(anyString())).thenAnswer(invocation ->
                Optional.of(Facility.builder()
                        .id(facilityId.incrementAndGet())
                        .name(invocation.getArgument(0))
                        .build()));
        when(hotelFacilityRepository.count()).thenReturn(99L);

        new HotelFacilitySeeder(
                hotelFacilityRepository, hotelRepository, facilityRepository).run();

        ArgumentCaptor<Iterable<HotelFacility>> captor = iterableCaptor();
        verify(hotelFacilityRepository, times(2)).saveAll(captor.capture());
        List<HotelFacility> assignments = captor.getAllValues().stream()
                .flatMap(values -> StreamSupport.stream(values.spliterator(), false))
                .toList();

        assertThat(assignments).hasSize(8);
        assertThat(assignments).allSatisfy(item -> assertThat(item.getHotel().getId()).isEqualTo(31L));
        assertThat(assignments).extracting(item -> item.getFacility().getName())
                .containsExactlyInAnyOrder(
                        "Lobby Lounge", "24-Hour Front Desk", "Free Wi-Fi",
                        "Breakfast Buffet", "Room Service", "Swimming Pool",
                        "24-Hour Security", "Restaurant");
        verify(hotelFacilityRepository, never()).count();
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    private static <T> ArgumentCaptor<Iterable<T>> iterableCaptor() {
        return (ArgumentCaptor) ArgumentCaptor.forClass(Iterable.class);
    }
}
