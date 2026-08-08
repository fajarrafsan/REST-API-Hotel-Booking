CREATE TABLE housekeeping_tasks (
    id BIGSERIAL PRIMARY KEY,
    room_unit_id BIGINT NOT NULL,
    booking_id BIGINT,
    task_type VARCHAR(50) NOT NULL,
    status VARCHAR(50) NOT NULL,
    assigned_to_user_id BIGINT,
    notes VARCHAR(1000),
    started_at TIMESTAMP,
    completed_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

CREATE INDEX idx_housekeeping_tasks_status ON housekeeping_tasks(status);
CREATE INDEX idx_housekeeping_tasks_room_unit_id ON housekeeping_tasks(room_unit_id);
