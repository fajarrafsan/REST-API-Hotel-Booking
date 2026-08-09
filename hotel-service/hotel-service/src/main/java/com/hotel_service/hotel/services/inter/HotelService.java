package com.hotel_service.hotel.services.inter;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.hotel_service.hotel.dto.request.CreateHotelRequest;
import com.hotel_service.hotel.dto.request.UpdateHotelRequest;
import com.hotel_service.hotel.dto.response.HotelResponse;
import com.hotel_service.hotel.models.HotelStatus;
import com.hotel_service.hotel.models.PropertyType;

public interface HotelService {
    
    HotelResponse createHotel(CreateHotelRequest request);

    HotelResponse updateHotel(Long id, UpdateHotelRequest request);

    HotelResponse getHotelById(Long id);

    /**
     * Public catalog detail: only {@link HotelStatus#ACTIVE} hotels are visible.
     */
    HotelResponse getActiveHotelById(Long id);

    Page<HotelResponse> getAllHotels(
            String keyword,
            String city,
            HotelStatus status,
            PropertyType propertyType,
            Pageable pageable);

    void deleteHotel(Long id);
}
