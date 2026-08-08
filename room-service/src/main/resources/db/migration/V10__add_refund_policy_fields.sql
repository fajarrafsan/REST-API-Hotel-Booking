-- Structured cancellation fields used only for REFUND policies.
-- Other policy types leave these NULL.
ALTER TABLE room_policies
    ADD COLUMN is_refundable BOOLEAN,
    ADD COLUMN free_cancel_days INT,
    ADD COLUMN fee_type VARCHAR(30),
    ADD COLUMN fee_value NUMERIC(15, 2);

-- Backfill existing seeded REFUND rows from their titles.
UPDATE room_policies
SET is_refundable = TRUE,
    free_cancel_days = 3,
    fee_type = 'FULL',
    fee_value = NULL
WHERE policy_type = 'REFUND'
  AND LOWER(title) LIKE '%refundable%'
  AND LOWER(title) NOT LIKE '%non%';

UPDATE room_policies
SET is_refundable = FALSE,
    free_cancel_days = 0,
    fee_type = 'FULL',
    fee_value = NULL
WHERE policy_type = 'REFUND'
  AND (LOWER(title) LIKE '%non-refundable%' OR LOWER(title) LIKE '%non refundable%');

-- Any remaining REFUND rows without structured values default to non-refundable.
UPDATE room_policies
SET is_refundable = FALSE,
    free_cancel_days = 0,
    fee_type = 'FULL',
    fee_value = NULL
WHERE policy_type = 'REFUND'
  AND is_refundable IS NULL;
