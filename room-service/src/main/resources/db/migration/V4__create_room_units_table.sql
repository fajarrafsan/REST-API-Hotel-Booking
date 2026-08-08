CREATE TABLE room_units (
    id BIGSERIAL PRIMARY KEY,
    room_id BIGINT NOT NULL,
    room_number VARCHAR(50) NOT NULL,
    floor INT,
    status VARCHAR(50) NOT NULL DEFAULT 'AVAILABLE',
    notes VARCHAR(500),
    created_at TIMESTAMP,
    updated_at TIMESTAMP,

    CONSTRAINT fk_room_units_rooms
        FOREIGN KEY (room_id)
        REFERENCES rooms(id)
        ON DELETE CASCADE,

    CONSTRAINT uk_room_units_room_number
        UNIQUE (room_id, room_number)
);

CREATE INDEX idx_room_units_room_id ON room_units(room_id);