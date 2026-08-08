CREATE TABLE room_images (
    id BIGSERIAL PRIMARY KEY,
    room_id BIGINT NOT NULL,
    image_url VARCHAR(500) NOT NULL,
    public_id VARCHAR(255),
    alt_text VARCHAR(200),
    display_order INT NOT NULL DEFAULT 0,
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,
    file_hash VARCHAR(64),
    created_at TIMESTAMP,
    updated_at TIMESTAMP,

    CONSTRAINT fk_room_images_rooms
        FOREIGN KEY (room_id)
        REFERENCES rooms(id)
        ON DELETE CASCADE
);

CREATE INDEX idx_room_images_room_id
    ON room_images(room_id);

CREATE INDEX idx_room_images_room_id_display_order
    ON room_images(room_id, display_order);

CREATE INDEX idx_room_images_room_id_file_hash
    ON room_images(room_id, file_hash);