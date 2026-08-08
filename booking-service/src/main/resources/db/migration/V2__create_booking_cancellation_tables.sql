CREATE TABLE booking_cancellations (
    id BIGSERIAL PRIMARY KEY,
    booking_id BIGINT NOT NULL,
    payment_id BIGINT,
    cancelled_by_user_id BIGINT NOT NULL,
    cancelled_by_role VARCHAR(30) NOT NULL,
    cancellation_type VARCHAR(50) NOT NULL,
    cancellation_reason VARCHAR(500),
    cancellation_policy_snapshot TEXT,
    refundable BOOLEAN NOT NULL,
    cancellation_fee_amount NUMERIC(15,2) NOT NULL DEFAULT 0,
    refund_amount NUMERIC(15,2) NOT NULL DEFAULT 0,
    refund_status VARCHAR(30) NOT NULL,
    status VARCHAR(30) NOT NULL,
    cancelled_at TIMESTAMP,
    created_at TIMESTAMP,
    updated_at TIMESTAMP,
    CONSTRAINT fk_booking_cancellations_bookings
        FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE CASCADE,
    CONSTRAINT uk_booking_cancellations_booking_id UNIQUE (booking_id)
);

CREATE INDEX idx_booking_cancellations_status ON booking_cancellations(status);
CREATE INDEX idx_booking_cancellations_refund_status ON booking_cancellations(refund_status);

CREATE TABLE booking_refunds (
    id BIGSERIAL PRIMARY KEY,
    cancellation_id BIGINT NOT NULL,
    payment_id BIGINT NOT NULL,
    refund_code VARCHAR(50) NOT NULL,
    gateway VARCHAR(30) NOT NULL,
    refund_amount NUMERIC(15,2) NOT NULL,
    refund_reason VARCHAR(500),
    gateway_refund_id VARCHAR(100),
    gateway_order_id VARCHAR(100),
    status VARCHAR(30) NOT NULL,
    requested_at TIMESTAMP,
    processed_at TIMESTAMP,
    failed_at TIMESTAMP,
    failure_reason VARCHAR(500),
    raw_request TEXT,
    raw_response TEXT,
    created_at TIMESTAMP,
    updated_at TIMESTAMP,
    CONSTRAINT fk_booking_refunds_cancellations
        FOREIGN KEY (cancellation_id) REFERENCES booking_cancellations(id) ON DELETE CASCADE,
    CONSTRAINT uk_booking_refunds_cancellation_id UNIQUE (cancellation_id),
    CONSTRAINT uk_booking_refunds_refund_code UNIQUE (refund_code)
);

CREATE INDEX idx_booking_refunds_payment_id ON booking_refunds(payment_id);
CREATE INDEX idx_booking_refunds_status ON booking_refunds(status);
