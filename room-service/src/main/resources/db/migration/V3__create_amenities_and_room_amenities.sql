CREATE TABLE amenities (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(150) NOT NULL UNIQUE,
    icon VARCHAR(100),
    amenity_group VARCHAR(50) NOT NULL,
    description TEXT,
    display_order INT NOT NULL DEFAULT 0,
    status VARCHAR(50) NOT NULL,
    created_at TIMESTAMP,
    updated_at TIMESTAMP
);

CREATE TABLE room_amenities (
    id BIGSERIAL PRIMARY KEY,
    room_id BIGINT NOT NULL,
    amenity_id BIGINT NOT NULL,
    display_order INT NOT NULL DEFAULT 1,
    created_at TIMESTAMP,
    updated_at TIMESTAMP,

    CONSTRAINT fk_room_amenities_rooms
        FOREIGN KEY (room_id)
        REFERENCES rooms(id)
        ON DELETE CASCADE,

    CONSTRAINT fk_room_amenities_amenities
        FOREIGN KEY (amenity_id)
        REFERENCES amenities(id)
        ON DELETE CASCADE,

    CONSTRAINT uk_room_amenities_room_amenity
        UNIQUE (room_id, amenity_id)
);

CREATE INDEX idx_room_amenities_room_id ON room_amenities(room_id);
CREATE INDEX idx_room_amenities_amenity_id ON room_amenities(amenity_id);