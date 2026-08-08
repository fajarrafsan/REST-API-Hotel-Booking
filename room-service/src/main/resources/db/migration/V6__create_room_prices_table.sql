CREATE TABLE room_prices (
    id BIGSERIAL PRIMARY KEY,
    room_id BIGINT NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    price_per_night NUMERIC(15,2) NOT NULL,
    status VARCHAR(50) NOT NULL,
    notes VARCHAR(500),
    created_at TIMESTAMP,
    updated_at TIMESTAMP,

    CONSTRAINT fk_room_prices_rooms
        FOREIGN KEY (room_id)
        REFERENCES rooms(id)
        ON DELETE CASCADE
);

CREATE INDEX idx_room_prices_room_date
    ON room_prices(room_id, start_date, end_date);