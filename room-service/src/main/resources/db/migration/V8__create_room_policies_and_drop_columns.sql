-- Buat tabel room_policies
CREATE TABLE room_policies (
    id BIGSERIAL PRIMARY KEY,
    room_id BIGINT NOT NULL,
    policy_type VARCHAR(50) NOT NULL,
    title VARCHAR(100),
    description VARCHAR(500),
    display_order INT NOT NULL DEFAULT 0,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP,
    updated_at TIMESTAMP,

    CONSTRAINT fk_room_policies_rooms
        FOREIGN KEY (room_id) REFERENCES rooms(id) ON DELETE CASCADE
);

CREATE INDEX idx_room_policies_room_id ON room_policies(room_id);
CREATE INDEX idx_room_policies_room_status ON room_policies(room_id, status);

-- Drop kolom boolean lama dari rooms
ALTER TABLE rooms DROP COLUMN smoking_allowed;
ALTER TABLE rooms DROP COLUMN breakfast_included;
ALTER TABLE rooms DROP COLUMN refundable;
