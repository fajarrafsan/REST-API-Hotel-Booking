-- BOOKING_NO_SHOW templates (guest never checked in; stay window ended).
-- EMAIL allowlisted alongside other high-signal customer emails.

INSERT INTO notification_templates (event_type, channel, title_template, message_template, is_active, created_at, updated_at)
SELECT 'BOOKING_NO_SHOW', 'IN_APP',
       'Booking {{bookingCode}} marked no-show',
       'Your booking {{bookingCode}} was marked as no-show because check-in did not happen before {{checkOutDate}}. The reservation has been released.',
       TRUE, NOW(), NOW()
WHERE NOT EXISTS (
    SELECT 1 FROM notification_templates
    WHERE event_type = 'BOOKING_NO_SHOW' AND channel = 'IN_APP'
);

INSERT INTO notification_templates (event_type, channel, title_template, message_template, is_active, created_at, updated_at)
SELECT 'BOOKING_NO_SHOW', 'EMAIL',
       'Booking {{bookingCode}} marked as no-show',
       'Hi {{guestName}},<br/><br/>Your booking <b>{{bookingCode}}</b> was marked as <b>no-show</b> because you did not check in before the scheduled check-out date ({{checkOutDate}}).<br/><br/>The room reservation has been released. Payment was not automatically refunded; contact the hotel if you have questions.<br/><br/>Thank you.',
       TRUE, NOW(), NOW()
WHERE NOT EXISTS (
    SELECT 1 FROM notification_templates
    WHERE event_type = 'BOOKING_NO_SHOW' AND channel = 'EMAIL'
);

-- Keep BOOKING_NO_SHOW email active in the customer allowlist.
UPDATE notification_templates
SET
    is_active = TRUE,
    updated_at = NOW()
WHERE
    channel = 'EMAIL'
    AND event_type IN (
        'BOOKING_CONFIRMED',
        'INVOICE_ISSUED',
        'BOOKING_CANCELLED',
        'BOOKING_NO_SHOW',
        'REFUND_SUCCESS',
        'REFUND_FAILED'
    );

UPDATE notification_templates
SET
    is_active = FALSE,
    updated_at = NOW()
WHERE
    channel = 'EMAIL'
    AND event_type NOT IN (
        'BOOKING_CONFIRMED',
        'INVOICE_ISSUED',
        'BOOKING_CANCELLED',
        'BOOKING_NO_SHOW',
        'REFUND_SUCCESS',
        'REFUND_FAILED'
    );
