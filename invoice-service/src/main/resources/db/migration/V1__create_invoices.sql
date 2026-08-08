CREATE TABLE invoices (
    id BIGSERIAL PRIMARY KEY,
    invoice_number VARCHAR(50) NOT NULL,
    booking_id BIGINT NOT NULL,
    booking_code VARCHAR(50) NOT NULL,
    payment_id BIGINT,
    payment_code VARCHAR(50),
    user_id BIGINT NOT NULL,
    hotel_id BIGINT NOT NULL,
    room_id BIGINT NOT NULL,

    customer_name VARCHAR(150),
    customer_email VARCHAR(150),
    hotel_name VARCHAR(200),
    room_name VARCHAR(200),

    invoice_date DATE NOT NULL,
    check_in_date DATE NOT NULL,
    check_out_date DATE NOT NULL,
    nights_count INTEGER NOT NULL,

    subtotal_amount NUMERIC(15, 2) NOT NULL,
    tax_amount NUMERIC(15, 2) NOT NULL,
    service_fee_amount NUMERIC(15, 2) NOT NULL,
    discount_amount NUMERIC(15, 2) NOT NULL,
    total_amount NUMERIC(15, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL,

    payment_method VARCHAR(50),
    paid_at TIMESTAMP,

    status VARCHAR(20) NOT NULL,
    issued_at TIMESTAMP,
    voided_at TIMESTAMP,
    void_reason VARCHAR(500),
    refunded_at TIMESTAMP,

    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,

    CONSTRAINT uk_invoices_invoice_number UNIQUE (invoice_number),
    CONSTRAINT uk_invoices_booking_id UNIQUE (booking_id)
);

CREATE INDEX idx_invoices_user_id ON invoices(user_id);
CREATE INDEX idx_invoices_hotel_id ON invoices(hotel_id);
CREATE INDEX idx_invoices_payment_id ON invoices(payment_id);
CREATE INDEX idx_invoices_booking_code ON invoices(booking_code);
CREATE INDEX idx_invoices_status ON invoices(status);
CREATE INDEX idx_invoices_invoice_date ON invoices(invoice_date);
