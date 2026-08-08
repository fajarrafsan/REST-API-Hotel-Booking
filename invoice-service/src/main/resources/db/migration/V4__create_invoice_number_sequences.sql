-- Counter per period so invoice numbers restart at 1 each day while staying
-- gap-free and collision-free across service instances. The increment is done
-- with an atomic upsert, which is why this is a table and not an in-memory
-- counter or a plain Postgres sequence (those cannot be reset per day safely).
CREATE TABLE invoice_number_sequences (
    period VARCHAR(20) PRIMARY KEY,
    last_number BIGINT NOT NULL
);
