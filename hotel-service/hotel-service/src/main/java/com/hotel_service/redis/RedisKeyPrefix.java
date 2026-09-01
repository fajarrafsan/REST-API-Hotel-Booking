package com.hotel_service.redis;

public final class RedisKeyPrefix {
    private RedisKeyPrefix() {
    }

    public static final String HOTEL_BY_ID = "hotel:id:";
    public static final String HOTEL_SEARCH = "hotel:search:";
    public static final String HOTEL_IMAGES = "hotel:images:";
    public static final String HOTEL_FACILITIES = "hotel:facilities:";
    public static final String FACILITIES_ALL = "facilities:all";
    public static final String FACILITY_BY_ID = "facility:id:";

    public static String hotelByIdKey(Long hotelId) {
        return HOTEL_BY_ID + hotelId;
    }

    public static String hotelSearchKey(
            String keyword, String city, String status, String propertyType,
            int page, int size, String sort) {
        return HOTEL_SEARCH
                + "kw:" + (keyword == null ? "null" : keyword) + ":"
                + "city:" + (city == null ? "null" : city) + ":"
                + "status:" + (status == null ? "null" : status) + ":"
                + "type:" + (propertyType == null ? "null" : propertyType) + ":"
                + "page:" + page + ":"
                + "size:" + size + ":"
                + "sort:" + sort;
    }

    public static String hotelImagesKey(Long hotelId) {
        return HOTEL_IMAGES + hotelId;
    }

    public static String hotelFacilitiesKey(Long hotelId) {
        return HOTEL_FACILITIES + hotelId;
    }

    public static String facilitiesAllKey() {
        return FACILITIES_ALL;
    }

    public static String facilityByIdKey(Long facilityId) {
        return FACILITY_BY_ID + facilityId;
    }
}