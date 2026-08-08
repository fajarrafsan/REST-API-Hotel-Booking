CREATE INDEX idx_room_images_file_hash
    ON room_images(file_hash);

CREATE INDEX idx_room_images_public_id
    ON room_images(public_id);