-- Customer emails only for: BOOKING_CONFIRMED, INVOICE_ISSUED, BOOKING_CANCELLED, REFUND_SUCCESS, REFUND_FAILED.
-- Polish confirmation email; deactivate other EMAIL templates (IN_APP stays active).

UPDATE notification_templates
SET
    title_template = 'Booking {{bookingCode}} Confirmed',
    message_template = 'Hi {{guestName}},<br/><br/>Your payment was received and your booking is confirmed. Here is your stay summary.<br/><br/><table role="presentation" width="100%" cellspacing="0" cellpadding="0" style="border:1px solid #e5e7eb;border-radius:10px;overflow:hidden;margin:0 0 16px 0;"><tr><td colspan="2" style="background-color:#f8fafc;padding:12px 14px;font-size:12px;font-weight:bold;color:#0f4c5c;border-bottom:1px solid #e5e7eb;">Booking confirmed</td></tr><tr><td style="padding:10px 14px;font-size:13px;color:#6b7280;width:38%;">Booking code</td><td style="padding:10px 14px;font-size:13px;color:#111827;"><b>{{bookingCode}}</b></td></tr><tr><td style="padding:10px 14px;font-size:13px;color:#6b7280;background-color:#fafafa;">Hotel</td><td style="padding:10px 14px;font-size:13px;color:#111827;background-color:#fafafa;">{{hotelName}}</td></tr><tr><td style="padding:10px 14px;font-size:13px;color:#6b7280;">Room</td><td style="padding:10px 14px;font-size:13px;color:#111827;">{{roomName}}</td></tr><tr><td style="padding:10px 14px;font-size:13px;color:#6b7280;background-color:#fafafa;">Check-in</td><td style="padding:10px 14px;font-size:13px;color:#111827;background-color:#fafafa;">{{checkInDate}}</td></tr><tr><td style="padding:10px 14px;font-size:13px;color:#6b7280;">Check-out</td><td style="padding:10px 14px;font-size:13px;color:#111827;">{{checkOutDate}}</td></tr><tr><td style="padding:10px 14px;font-size:13px;color:#6b7280;background-color:#fafafa;">Duration</td><td style="padding:10px 14px;font-size:13px;color:#111827;background-color:#fafafa;">{{nightsCount}} night(s)</td></tr><tr><td style="padding:10px 14px;font-size:13px;color:#6b7280;">Guests</td><td style="padding:10px 14px;font-size:13px;color:#111827;">{{guestCountLabel}}</td></tr><tr><td style="padding:10px 14px;font-size:13px;color:#6b7280;background-color:#fafafa;">Payment</td><td style="padding:10px 14px;font-size:13px;color:#111827;background-color:#fafafa;">{{paymentStatusLabel}}</td></tr><tr><td style="padding:12px 14px;font-size:13px;color:#6b7280;border-top:1px solid #e5e7eb;">Total paid</td><td style="padding:12px 14px;font-size:15px;color:#0f4c5c;border-top:1px solid #e5e7eb;"><b>{{currency}} {{totalAmount}}</b></td></tr></table><p style="margin:0 0 14px 0;font-size:13px;line-height:20px;color:#374151;">Your invoice with PDF attachment will arrive in a separate email shortly.</p><p style="margin:0;"><a href="{{frontendBaseUrl}}" style="display:inline-block;background-color:#0f4c5c;color:#ffffff;text-decoration:none;padding:10px 16px;border-radius:8px;font-size:13px;font-weight:bold;">Open Roomly</a></p>',
    is_active = TRUE,
    updated_at = NOW()
WHERE
    event_type = 'BOOKING_CONFIRMED'
    AND channel = 'EMAIL';

-- Keep high-signal customer EMAIL templates active.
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
        'REFUND_SUCCESS',
        'REFUND_FAILED'
    );

-- Deactivate noisy EMAIL templates (IN_APP templates stay active for frontend).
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
        'REFUND_SUCCESS',
        'REFUND_FAILED'
    );