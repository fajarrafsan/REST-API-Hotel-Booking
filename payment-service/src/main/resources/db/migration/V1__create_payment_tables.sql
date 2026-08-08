CREATE TABLE payments (
    id BIGSERIAL PRIMARY KEY,
    payment_code VARCHAR(50) NOT NULL UNIQUE,
    booking_id BIGINT NOT NULL UNIQUE,
    booking_code VARCHAR(50) NOT NULL,
    user_id BIGINT NOT NULL,
    hotel_id BIGINT NOT NULL,
    room_id BIGINT NOT NULL,
    gateway VARCHAR(30) NOT NULL,
    payment_method VARCHAR(50),
    amount NUMERIC(15,2) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'IDR',
    status VARCHAR(30) NOT NULL,
    transaction_id VARCHAR(100),
    order_id VARCHAR(100) NOT NULL UNIQUE,
    snap_token VARCHAR(255),
    redirect_url TEXT,
    paid_at TIMESTAMP,
    expired_at TIMESTAMP,
    cancelled_at TIMESTAMP,
    failure_reason VARCHAR(500),
    raw_request TEXT,
    raw_response TEXT,
    created_at TIMESTAMP,
    updated_at TIMESTAMP
);

CREATE INDEX idx_payments_booking_id ON payments(booking_id);
CREATE INDEX idx_payments_order_id ON payments(order_id);
CREATE INDEX idx_payments_status ON payments(status);

CREATE TABLE payment_events (
    id BIGSERIAL PRIMARY KEY,
    payment_id BIGINT NOT NULL,
    from_status VARCHAR(30),
    to_status VARCHAR(30),
    event_type VARCHAR(50) NOT NULL,
    message VARCHAR(500),
    raw_payload TEXT,
    created_at TIMESTAMP,
    CONSTRAINT fk_payment_events_payments
        FOREIGN KEY (payment_id)
        REFERENCES payments(id)
        ON DELETE CASCADE
);

CREATE INDEX idx_payment_events_payment_id ON payment_events(payment_id);