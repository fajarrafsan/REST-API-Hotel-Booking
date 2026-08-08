-- Stub table for test environment (hotels belongs to hotel-service in production)
CREATE TABLE hotels (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(200) NOT NULL
);
