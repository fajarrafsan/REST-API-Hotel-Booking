CREATE TABLE notification_templates (
    id BIGSERIAL PRIMARY KEY,
    event_type VARCHAR(50) NOT NULL,
    channel VARCHAR(20) NOT NULL,
    title_template VARCHAR(200) NOT NULL,
    message_template VARCHAR(4000) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT uk_notification_templates_event_channel UNIQUE (event_type, channel)
);

CREATE INDEX idx_notification_templates_event_type ON notification_templates(event_type);
