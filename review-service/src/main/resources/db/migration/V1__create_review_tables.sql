CREATE TABLE reviews (
    id              BIGSERIAL PRIMARY KEY,
    review_code     VARCHAR(50) NOT NULL,
    booking_id      BIGINT NOT NULL,
    user_id         BIGINT NOT NULL,
    hotel_id        BIGINT NOT NULL,
    room_id         BIGINT NOT NULL,
    rating          INT NOT NULL,
    title           VARCHAR(200),
    comment         TEXT,
    status          VARCHAR(30) NOT NULL,
    is_verified_stay BOOLEAN NOT NULL DEFAULT TRUE,
    is_anonymous    BOOLEAN NOT NULL DEFAULT FALSE,
    helpful_count   INT NOT NULL DEFAULT 0,
    created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_reviews_review_code UNIQUE (review_code),
    CONSTRAINT uk_reviews_booking_id UNIQUE (booking_id),
    CONSTRAINT chk_reviews_rating CHECK (rating >= 1 AND rating <= 5)
);

CREATE INDEX idx_reviews_hotel_id ON reviews (hotel_id);
CREATE INDEX idx_reviews_room_id ON reviews (room_id);
CREATE INDEX idx_reviews_user_id ON reviews (user_id);
CREATE INDEX idx_reviews_status ON reviews (status);

CREATE TABLE review_summaries (
    id              BIGSERIAL PRIMARY KEY,
    hotel_id        BIGINT NOT NULL,
    room_id         BIGINT,
    total_reviews   INT NOT NULL DEFAULT 0,
    average_rating  NUMERIC(3, 2) NOT NULL DEFAULT 0,
    rating_1_count  INT NOT NULL DEFAULT 0,
    rating_2_count  INT NOT NULL DEFAULT 0,
    rating_3_count  INT NOT NULL DEFAULT 0,
    rating_4_count  INT NOT NULL DEFAULT 0,
    rating_5_count  INT NOT NULL DEFAULT 0,
    updated_at      TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX uk_review_summaries_hotel
    ON review_summaries (hotel_id)
    WHERE room_id IS NULL;

CREATE UNIQUE INDEX uk_review_summaries_hotel_room
    ON review_summaries (hotel_id, room_id)
    WHERE room_id IS NOT NULL;
