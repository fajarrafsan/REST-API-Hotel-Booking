package com.hotel_service.hotel.services.inter;

import java.util.List;

import com.hotel_service.hotel.dto.response.WishlistItemResponse;
import com.hotel_service.hotel.dto.response.WishlistStatusResponse;

public interface WishlistService {

    List<WishlistItemResponse> listMine();

    WishlistItemResponse add(Long hotelId);

    void remove(Long hotelId);

    WishlistStatusResponse status(Long hotelId);
}
