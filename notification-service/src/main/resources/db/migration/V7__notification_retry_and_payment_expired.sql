ALTER TABLE notifications
ADD COLUMN IF NOT EXISTS attempt_count INT NOT NULL DEFAULT 0;

ALTER TABLE notifications
ADD COLUMN IF NOT EXISTS failure_reason VARCHAR(1000);

CREATE INDEX IF NOT EXISTS idx_notifications_delivery_retry ON notifications (
    channel,
    delivery_status,
    updated_at
);

INSERT INTO
    notification_templates (
        event_type,
        channel,
        title_template,
        message_template,
        is_active,
        created_at,
        updated_at
    )
SELECT 'PAYMENT_EXPIRED', 'IN_APP', 'Payment Expired', 'Payment {{paymentCode}} for booking {{bookingCode}} expired before it was completed.', TRUE, NOW(), NOW()
WHERE
    NOT EXISTS (
        SELECT 1
        FROM notification_templates
        WHERE
            event_type = 'PAYMENT_EXPIRED'
            AND channel = 'IN_APP'
    );

INSERT INTO
    notification_templates (
        event_type,
        channel,
        title_template,
        message_template,
        is_active,
        created_at,
        updated_at
    )
SELECT 'PAYMENT_EXPIRED', 'EMAIL', 'Payment Expired for {{bookingCode}}', 'Hi,<br/><br/>Your payment for booking <b>{{bookingCode}}</b> expired before it was completed.<br/>Payment reference: {{paymentCode}}.<br/><br/>Please create a new booking if you still wish to stay with us.', TRUE, NOW(), NOW()
WHERE
    NOT EXISTS (
        SELECT 1
        FROM notification_templates
        WHERE
            event_type = 'PAYMENT_EXPIRED'
            AND channel = 'EMAIL'
    );