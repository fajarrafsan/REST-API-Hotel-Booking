package com.room_service.redis;

public final class RedisKeyPrefix {
    private RedisKeyPrefix() {
    }

    public static final String ROOM_BY_ID = "room:id:";
    public static final String ROOMS_BY_HOTEL = "room:hotel:";
    public static final String ROOM_IMAGES = "room:images:";
    public static final String AMENITIES_ALL = "amenities:all";
    public static final String AMENITY_BY_ID = "amenity:id:";
    public static final String ROOM_AMENITIES = "room:amenities:";
    public static final String AMENITIES_TOP = "amenities:top";
    public static final String AMENITIES_GROUPED = "amenities:grouped";
    public static final String ROOM_AMENITIES_TOP = "room:amenities:top:";
    public static final String ROOM_AMENITIES_GROUPED = "room:amenities:grouped:";
    public static final String ROOM_PRICES = "room:prices:";
    public static final String ROOM_PRICE_QUOTE = "room:price:quote:";
    public static final String ROOM_AVAILABILITY = "room:availability:";
    public static final String ROOM_UNITS = "room:units:";
    public static final String ROOM_COMPOSITIONS = "room:compositions:";
    public static final String ROOM_REFUND_POLICY = "room:refund-policy:";

    public static String roomByIdKey(Long roomId) {
        return ROOM_BY_ID + roomId;
    }

    public static String roomRefundPolicyKey(Long roomId) {
        return ROOM_REFUND_POLICY + roomId;
    }

    public static String roomsByHotelIdKey(Long hotelId) {
        return ROOMS_BY_HOTEL + hotelId;
    }

    public static String roomImagesKey(Long roomId) {
        return ROOM_IMAGES + roomId;
    }

    public static String amenitiesAllKey() {
        return AMENITIES_ALL;
    }

    public static String amenityByIdKey(Long amenityId) {
        return AMENITY_BY_ID + amenityId;
    }

    public static String roomAmenitiesKey(Long roomId) {
        return ROOM_AMENITIES + roomId;
    }

    public static String amenitiesTopKey() {
        return AMENITIES_TOP;
    }

    public static String amenitiesGroupedKey() {
        return AMENITIES_GROUPED;
    }

    public static String roomAmenitiesTopKey(Long roomId) {
        return ROOM_AMENITIES_TOP + roomId;
    }

    public static String roomAmenitiesGroupedKey(Long roomId) {
        return ROOM_AMENITIES_GROUPED + roomId;
    }

    public static String roomPricesKey(Long roomId) {
        return ROOM_PRICES + roomId;
    }

    public static String roomPriceQuoteKey(Long roomId, java.time.LocalDate date) {
        return ROOM_PRICE_QUOTE + roomId + ":" + date;
    }

    public static String roomAvailabilityKey(Long roomId, java.time.LocalDate startDate, java.time.LocalDate endDate) {
        return ROOM_AVAILABILITY + roomId + ":" + startDate + ":" + endDate;
    }

    public static String roomUnitsKey(Long roomId) {
        return ROOM_UNITS + roomId;
    }

    public static String roomCompositionsKey(Long roomId) {
        return ROOM_COMPOSITIONS + roomId;
    }
}