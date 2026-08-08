package com.room_service.room.repository;

import java.math.BigDecimal;
import org.springframework.data.jpa.domain.Specification;

import com.room_service.room.model.room.Room;
import com.room_service.room.model.room.RoomStatus;

public final class RoomSpecification {

    private RoomSpecification() {
    }

    public static Specification<Room> hotelIdEquals(Long hotelId) {
        return (root, query, cb) -> {
            if (hotelId == null) {
                return cb.conjunction();
            }
            return cb.equal(root.get("hotelId"), hotelId);
        };
    }

    public static Specification<Room> nameContains(String keyword) {
        return (root, query, cb) -> {
            if (keyword == null || keyword.isBlank()) {
                return cb.conjunction();
            }
            String like = "%" + keyword.toLowerCase() + "%";
            return cb.like(cb.lower(root.get("roomName")), like);
        };
    }

    public static Specification<Room> maxOccupancyGreaterThanOrEqual(Integer minCapacity) {
        return (root, query, cb) -> {
            if (minCapacity == null) {
                return cb.conjunction();
            }
            return cb.greaterThanOrEqualTo(root.get("maxOccupancy"), minCapacity);
        };
    }

    public static Specification<Room> basePriceLessThanOrEqual(BigDecimal maxPrice) {
        return (root, query, cb) -> {
            if (maxPrice == null) {
                return cb.conjunction();
            }
            return cb.lessThanOrEqualTo(root.get("basePrice"), maxPrice);
        };
    }

    public static Specification<Room> statusEquals(RoomStatus status) {
        return (root, query, cb) -> {
            if (status == null) {
                return cb.conjunction();
            }
            return cb.equal(root.get("status"), status);
        };
    }
}
