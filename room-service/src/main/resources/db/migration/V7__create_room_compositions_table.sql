CREATE TABLE room_compositions (
    id BIGSERIAL PRIMARY KEY,
    room_id BIGINT NOT NULL,
    area_type VARCHAR(50) NOT NULL,
    label VARCHAR(100) NOT NULL,
    item_type VARCHAR(50) NOT NULL,
    quantity INT NOT NULL,
    is_optional BOOLEAN NOT NULL,
    display_order INT NOT NULL,
    notes VARCHAR(500),
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP,
    updated_at TIMESTAMP,

    CONSTRAINT fk_room_compositions_rooms
        FOREIGN KEY (room_id)
        REFERENCES rooms(id)
        ON DELETE CASCADE
);

CREATE INDEX idx_room_compositions_room_id
    ON room_compositions(room_id);

CREATE INDEX idx_room_compositions_room_display_order
    ON room_compositions(room_id, display_order);