CREATE TABLE room_availabilities (
    id BIGSERIAL PRIMARY KEY,
    room_id BIGINT NOT NULL,
    availability_date DATE NOT NULL,
    total_inventory INT NOT NULL,
    available_inventory INT NOT NULL,
    reserved_inventory INT NOT NULL,
    maintenance_inventory INT NOT NULL,
    status VARCHAR(50) NOT NULL,
    notes VARCHAR(500),
    created_at TIMESTAMP,
    updated_at TIMESTAMP,

    CONSTRAINT fk_room_availabilities_rooms
        FOREIGN KEY (room_id)
        REFERENCES rooms(id)
        ON DELETE CASCADE,

    CONSTRAINT uk_room_availabilities_room_date
        UNIQUE (room_id, availability_date)
);

CREATE INDEX idx_room_availabilities_room_id
    ON room_availabilities(room_id);

CREATE INDEX idx_room_availabilities_room_date
    ON room_availabilities(room_id, availability_date);