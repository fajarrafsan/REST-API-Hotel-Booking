-- 1. hotels
CREATE TABLE hotels (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    description TEXT NOT NULL,
    star_rating INT NOT NULL,
    phone VARCHAR(30),
    email VARCHAR(120),
    website VARCHAR(255),
    country VARCHAR(100) NOT NULL,
    province VARCHAR(100) NOT NULL,
    city VARCHAR(100) NOT NULL,
    district VARCHAR(100),
    postal_code VARCHAR(20),
    address TEXT NOT NULL,
    latitude DOUBLE PRECISION,
    longitude DOUBLE PRECISION,
    check_in_time TIME,
    check_out_time TIME,
    thumbnail_url VARCHAR(255),
    status VARCHAR(50) NOT NULL,
    created_at TIMESTAMP,
    updated_at TIMESTAMP,
    created_by BIGINT,
    updated_by BIGINT
);

-- 2. facilities
CREATE TABLE facilities (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    icon VARCHAR(100),
    category VARCHAR(50) NOT NULL,
    description VARCHAR(500),
    status VARCHAR(50) NOT NULL,
    created_at TIMESTAMP,
    updated_at TIMESTAMP
);

-- 3. hotel_images
CREATE TABLE hotel_images (
    id BIGSERIAL PRIMARY KEY,
    hotel_id BIGINT NOT NULL,
    image_url VARCHAR(500) NOT NULL,
    public_id VARCHAR(255),
    alt_text VARCHAR(150),
    display_order INT NOT NULL,
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,
    file_hash VARCHAR(64),
    created_at TIMESTAMP,
    updated_at TIMESTAMP,
    CONSTRAINT fk_hotel_images_hotel
        FOREIGN KEY (hotel_id) REFERENCES hotels(id)
);

CREATE INDEX idx_hotel_images_hotel_id ON hotel_images(hotel_id);

-- 4. hotel_facilities
CREATE TABLE hotel_facilities (
    id BIGSERIAL PRIMARY KEY,
    hotel_id BIGINT NOT NULL,
    facility_id BIGINT NOT NULL,
    created_at TIMESTAMP,
    updated_at TIMESTAMP,
    CONSTRAINT fk_hotel_facilities_hotel
        FOREIGN KEY (hotel_id) REFERENCES hotels(id),
    CONSTRAINT fk_hotel_facilities_facility
        FOREIGN KEY (facility_id) REFERENCES facilities(id),
    CONSTRAINT uk_hotel_facility
        UNIQUE (hotel_id, facility_id)
);

CREATE INDEX idx_hotel_facilities_hotel_id ON hotel_facilities(hotel_id);
CREATE INDEX idx_hotel_facilities_facility_id ON hotel_facilities(facility_id);