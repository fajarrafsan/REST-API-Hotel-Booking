ALTER TABLE bookings
    ADD COLUMN cancellation_policy_snapshot TEXT,
    ADD COLUMN policy_refundable BOOLEAN,
    ADD COLUMN policy_free_cancel_days INT;
