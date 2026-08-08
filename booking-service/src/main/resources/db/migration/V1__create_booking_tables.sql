CREATE TABLE bookings (
    id BIGSERIAL PRIMARY KEY,
    booking_code VARCHAR(50) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    hotel_id BIGINT NOT NULL,
    room_id BIGINT NOT NULL,
    assigned_room_unit_id BIGINT,
    check_in_date DATE NOT NULL,
    check_out_date DATE NOT NULL,
    adult_count INT NOT NULL,
    child_count INT NOT NULL,
    nights_count INT NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'IDR',
    subtotal_amount NUMERIC(15,2) NOT NULL,
    tax_amount NUMERIC(15,2) NOT NULL,
    service_fee_amount NUMERIC(15,2) NOT NULL,
    discount_amount NUMERIC(15,2) NOT NULL,
    total_amount NUMERIC(15,2) NOT NULL,
    special_request TEXT,
    status VARCHAR(30) NOT NULL,
    payment_status VARCHAR(30) NOT NULL,
    hold_expires_at TIMESTAMP,
    confirmed_at TIMESTAMP,
    cancelled_at TIMESTAMP,
    checked_in_at TIMESTAMP,
    checked_out_at TIMESTAMP,
    created_at TIMESTAMP,
    updated_at TIMESTAMP
);

CREATE INDEX idx_bookings_user_id ON bookings(user_id);
CREATE INDEX idx_bookings_room_id ON bookings(room_id);
CREATE INDEX idx_bookings_code ON bookings(booking_code);

CREATE TABLE booking_guests (
    id BIGSERIAL PRIMARY KEY,
    booking_id BIGINT NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    email VARCHAR(150),
    phone VARCHAR(30),
    is_primary_guest BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP,
    updated_at TIMESTAMP,
    CONSTRAINT fk_booking_guests_bookings
        FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE CASCADE
);

CREATE TABLE booking_nights (
    id BIGSERIAL PRIMARY KEY,
    booking_id BIGINT NOT NULL,
    stay_date DATE NOT NULL,
    room_price_id BIGINT,
    room_availability_id BIGINT,
    price_per_night NUMERIC(15,2) NOT NULL,
    availability_status_snapshot VARCHAR(50) NOT NULL,
    created_at TIMESTAMP,
    CONSTRAINT fk_booking_nights_bookings
        FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE CASCADE,
    CONSTRAINT uq_booking_nights_booking_date UNIQUE (booking_id, stay_date)
);