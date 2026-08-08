CREATE TABLE notification_delivery_logs (
    id BIGSERIAL PRIMARY KEY,
    notification_id BIGINT NOT NULL,
    channel VARCHAR(20) NOT NULL,
    provider VARCHAR(50),
    provider_message_id VARCHAR(150),
    status VARCHAR(20) NOT NULL,
    error_message VARCHAR(1000),
    raw_request VARCHAR(2000),
    raw_response VARCHAR(2000),
    created_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_notification_delivery_logs_notification FOREIGN KEY (notification_id)
        REFERENCES notifications(id) ON DELETE CASCADE
);

CREATE INDEX idx_notification_delivery_logs_notification ON notification_delivery_logs(notification_id);
CREATE INDEX idx_notification_delivery_logs_status ON notification_delivery_logs(status);
