ALTER TABLE housekeeping_tasks ADD COLUMN hotel_id BIGINT;

CREATE INDEX idx_housekeeping_tasks_hotel_id ON housekeeping_tasks(hotel_id);
