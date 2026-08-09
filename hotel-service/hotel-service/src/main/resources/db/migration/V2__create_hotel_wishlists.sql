CREATE TABLE hotel_wishlists (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    hotel_id BIGINT NOT NULL REFERENCES hotels(id),
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_hotel_wishlists_user_hotel UNIQUE (user_id, hotel_id)
);

CREATE INDEX idx_hotel_wishlists_user_id ON hotel_wishlists(user_id);
