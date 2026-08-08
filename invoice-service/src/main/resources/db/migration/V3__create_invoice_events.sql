CREATE TABLE invoice_events (
    id BIGSERIAL PRIMARY KEY,
    invoice_id BIGINT NOT NULL,
    from_status VARCHAR(20),
    to_status VARCHAR(20),
    event_type VARCHAR(50) NOT NULL,
    message VARCHAR(500),
    raw_payload TEXT,
    created_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_invoice_events_invoices FOREIGN KEY (invoice_id) REFERENCES invoices(id) ON DELETE CASCADE
);

CREATE INDEX idx_invoice_events_invoice_id ON invoice_events(invoice_id);
CREATE INDEX idx_invoice_events_created_at ON invoice_events(created_at);
