CREATE TABLE rooms (
    id BIGSERIAL PRIMARY KEY,
    hotel_id BIGINT NOT NULL,
    room_name VARCHAR(150) NOT NULL,
    description TEXT,
    base_price NUMERIC(15,2) NOT NULL,
    capacity_adult INT NOT NULL,
    capacity_child INT NOT NULL,
    max_occupancy INT NOT NULL,
    total_beds INT NOT NULL,
    room_size DOUBLE PRECISION,
    room_size_unit VARCHAR(20),
    view_type VARCHAR(50),
    smoking_allowed BOOLEAN,
    breakfast_included BOOLEAN,
    refundable BOOLEAN,
    status VARCHAR(50) NOT NULL,
    created_at TIMESTAMP,
    updated_at TIMESTAMP
);

CREATE INDEX idx_rooms_hotel_id ON rooms(hotel_id);

-- Nama kamar yang berstatus DELETED bisa dipakai ulang
-- Partial index: case-sensitive (LOWER tidak didukung H2 di test, case check di application layer)
CREATE UNIQUE INDEX uk_active_room_name
    ON rooms (hotel_id, room_name)
    WHERE status != 'DELETED';