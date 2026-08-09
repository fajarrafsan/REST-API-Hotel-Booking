package com.hotel_service.hotel.repository;

import org.springframework.data.jpa.domain.Specification;

import com.hotel_service.hotel.models.Hotel;
import com.hotel_service.hotel.models.HotelStatus;
import com.hotel_service.hotel.models.PropertyType;

public final class HotelSpecification {

    private HotelSpecification() {
    }

    public static Specification<Hotel> keywordContains(String keyword) {
        return (root, query, cb) -> {
            if (keyword == null || keyword.isBlank()) {
                return cb.conjunction();
            }

            String like = "%" + keyword.toLowerCase() + "%";

            return cb.or(
                    cb.like(cb.lower(root.get("name")), like),
                    cb.like(cb.lower(root.get("city")), like),
                    cb.like(cb.lower(root.get("address")), like));
        };
    }

    public static Specification<Hotel> cityEquals(String city) {
        return (root, query, cb) -> {
            if (city == null || city.isBlank()) {
                return cb.conjunction();
            }
            return cb.equal(cb.lower(root.get("city")), city.toLowerCase());
        };
    }

    public static Specification<Hotel> statusEquals(HotelStatus status) {
        return (root, query, cb) -> {
            if (status == null) {
                return cb.conjunction();
            }
            return cb.equal(root.get("status"), status);
        };
    }

    public static Specification<Hotel> propertyTypeEquals(PropertyType propertyType) {
        return (root, query, cb) -> {
            if (propertyType == null) {
                return cb.conjunction();
            }
            return cb.equal(root.get("propertyType"), propertyType);
        };
    }
}
