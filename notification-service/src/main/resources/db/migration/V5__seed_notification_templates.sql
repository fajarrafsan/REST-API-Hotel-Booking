INSERT INTO notification_templates (event_type, channel, title_template, message_template, is_active, created_at, updated_at) VALUES
('BOOKING_CREATED', 'IN_APP', 'Booking Created', 'Your booking {{bookingCode}} has been created. Please complete the payment before {{holdExpiresAt}}.', TRUE, NOW(), NOW()),
('BOOKING_CREATED', 'EMAIL', 'Booking {{bookingCode}} Created', 'Hi {{guestName}},<br/><br/>Your booking <b>{{bookingCode}}</b> has been created for {{checkInDate}} to {{checkOutDate}} ({{nightsCount}} night(s)).<br/>Total: <b>{{currency}} {{totalAmount}}</b>.<br/><br/>Please complete the payment before {{holdExpiresAt}} or the reservation will be released automatically.', TRUE, NOW(), NOW()),

('BOOKING_CONFIRMED', 'IN_APP', 'Booking Confirmed', 'Your booking {{bookingCode}} has been confirmed. See you on {{checkInDate}}.', TRUE, NOW(), NOW()),
('BOOKING_CONFIRMED', 'EMAIL', 'Booking {{bookingCode}} Confirmed', 'Hi {{guestName}},<br/><br/>Great news, your booking <b>{{bookingCode}}</b> is confirmed.<br/>Check-in: {{checkInDate}}<br/>Check-out: {{checkOutDate}}<br/>Total paid: <b>{{currency}} {{totalAmount}}</b>.<br/><br/>We look forward to welcoming you.', TRUE, NOW(), NOW()),

('BOOKING_CANCELLED', 'IN_APP', 'Booking Cancelled', 'Your booking {{bookingCode}} has been cancelled.', TRUE, NOW(), NOW()),
('BOOKING_CANCELLED', 'EMAIL', 'Booking {{bookingCode}} Cancelled', 'Hi {{guestName}},<br/><br/>Your booking <b>{{bookingCode}}</b> for {{checkInDate}} has been cancelled.<br/>If a payment was made, the refund will be processed according to our cancellation policy.', TRUE, NOW(), NOW()),

('BOOKING_EXPIRED', 'IN_APP', 'Booking Expired', 'Your booking {{bookingCode}} expired because the payment was not completed in time.', TRUE, NOW(), NOW()),
('BOOKING_EXPIRED', 'EMAIL', 'Booking {{bookingCode}} Expired', 'Hi {{guestName}},<br/><br/>Your booking <b>{{bookingCode}}</b> expired because the payment was not completed within the hold period. The room has been released.<br/><br/>You are welcome to book again at any time.', TRUE, NOW(), NOW()),

('PAYMENT_CREATED', 'IN_APP', 'Payment Pending', 'Payment {{paymentCode}} for booking {{bookingCode}} is waiting to be completed.', TRUE, NOW(), NOW()),
('PAYMENT_CREATED', 'EMAIL', 'Complete Your Payment for {{bookingCode}}', 'Hi,<br/><br/>A payment of <b>{{currency}} {{amount}}</b> has been created for booking <b>{{bookingCode}}</b>.<br/>Payment reference: {{paymentCode}}.<br/><br/>Please complete it soon to secure your reservation.', TRUE, NOW(), NOW()),

('PAYMENT_SUCCESS', 'IN_APP', 'Payment Successful', 'We received your payment of {{currency}} {{amount}} for booking {{bookingCode}}.', TRUE, NOW(), NOW()),
('PAYMENT_SUCCESS', 'EMAIL', 'Payment Received for {{bookingCode}}', 'Hi,<br/><br/>We have received your payment of <b>{{currency}} {{amount}}</b> for booking <b>{{bookingCode}}</b>.<br/>Payment reference: {{paymentCode}}.<br/><br/>Your reservation is now confirmed.', TRUE, NOW(), NOW()),

('PAYMENT_FAILED', 'IN_APP', 'Payment Failed', 'Payment {{paymentCode}} for booking {{bookingCode}} could not be processed.', TRUE, NOW(), NOW()),
('PAYMENT_FAILED', 'EMAIL', 'Payment Failed for {{bookingCode}}', 'Hi,<br/><br/>Unfortunately your payment for booking <b>{{bookingCode}}</b> could not be processed.<br/>Reason: {{failureReason}}.<br/><br/>Please try again before the reservation hold expires.', TRUE, NOW(), NOW()),

('REFUND_REQUESTED', 'IN_APP', 'Refund Requested', 'A refund for booking {{bookingCode}} has been requested.', TRUE, NOW(), NOW()),
('REFUND_REQUESTED', 'EMAIL', 'Refund Requested for {{bookingCode}}', 'Hi,<br/><br/>We have received a refund request for booking <b>{{bookingCode}}</b> amounting to <b>{{currency}} {{amount}}</b>.<br/>We will notify you once it is processed.', TRUE, NOW(), NOW()),

('REFUND_SUCCESS', 'IN_APP', 'Refund Processed', 'Your refund of {{currency}} {{amount}} for booking {{bookingCode}} has been processed.', TRUE, NOW(), NOW()),
('REFUND_SUCCESS', 'EMAIL', 'Refund Processed for {{bookingCode}}', 'Hi,<br/><br/>Your refund of <b>{{currency}} {{amount}}</b> for booking <b>{{bookingCode}}</b> has been processed.<br/>Depending on your bank, it may take a few business days to appear.', TRUE, NOW(), NOW()),

('REFUND_FAILED', 'IN_APP', 'Refund Failed', 'The refund for booking {{bookingCode}} could not be processed.', TRUE, NOW(), NOW()),
('REFUND_FAILED', 'EMAIL', 'Refund Failed for {{bookingCode}}', 'Hi,<br/><br/>We could not process the refund for booking <b>{{bookingCode}}</b>.<br/>Reason: {{failureReason}}.<br/><br/>Our team will contact you shortly.', TRUE, NOW(), NOW()),

('CHECKIN_REMINDER', 'IN_APP', 'Check-in Tomorrow', 'Your stay for booking {{bookingCode}} starts on {{checkInDate}}.', TRUE, NOW(), NOW()),
('CHECKIN_REMINDER', 'EMAIL', 'Reminder: Check-in on {{checkInDate}}', 'Hi {{guestName}},<br/><br/>This is a friendly reminder that your check-in for booking <b>{{bookingCode}}</b> is on <b>{{checkInDate}}</b>.<br/><br/>Please have your booking code ready at the front desk.', TRUE, NOW(), NOW()),

('CHECKIN_SUCCESS', 'IN_APP', 'Checked In', 'You are checked in for booking {{bookingCode}}. Enjoy your stay.', TRUE, NOW(), NOW()),
('CHECKIN_SUCCESS', 'EMAIL', 'Welcome! You are checked in', 'Hi {{guestName}},<br/><br/>You are now checked in for booking <b>{{bookingCode}}</b>.<br/>Check-out is scheduled for {{checkOutDate}}.<br/><br/>Enjoy your stay.', TRUE, NOW(), NOW()),

('CHECKOUT_REMINDER', 'IN_APP', 'Check-out Today', 'Your check-out for booking {{bookingCode}} is scheduled today ({{checkOutDate}}).', TRUE, NOW(), NOW()),
('CHECKOUT_REMINDER', 'EMAIL', 'Reminder: Check-out on {{checkOutDate}}', 'Hi {{guestName}},<br/><br/>Just a reminder that your check-out for booking <b>{{bookingCode}}</b> is scheduled for <b>{{checkOutDate}}</b>.<br/><br/>Thank you for staying with us.', TRUE, NOW(), NOW()),

('CHECKOUT_SUCCESS', 'IN_APP', 'Checked Out', 'You have checked out from booking {{bookingCode}}. Thank you for staying with us.', TRUE, NOW(), NOW()),
('CHECKOUT_SUCCESS', 'EMAIL', 'Thank You for Staying with Us', 'Hi {{guestName}},<br/><br/>You have successfully checked out from booking <b>{{bookingCode}}</b>.<br/><br/>We hope to see you again soon.', TRUE, NOW(), NOW()),

('HOUSEKEEPING_TASK_CREATED', 'IN_APP', 'New Housekeeping Task', 'A {{taskType}} task has been created for room unit {{roomUnitId}}.', TRUE, NOW(), NOW()),
('HOUSEKEEPING_TASK_CREATED', 'EMAIL', 'New Housekeeping Task #{{taskId}}', 'Hi,<br/><br/>A new <b>{{taskType}}</b> task (#{{taskId}}) has been created for room unit <b>{{roomUnitId}}</b>.<br/>Notes: {{notes}}', TRUE, NOW(), NOW()),

('HOUSEKEEPING_TASK_STARTED', 'IN_APP', 'Housekeeping Task Started', 'Task #{{taskId}} for room unit {{roomUnitId}} is now in progress.', TRUE, NOW(), NOW()),
('HOUSEKEEPING_TASK_STARTED', 'EMAIL', 'Housekeeping Task #{{taskId}} Started', 'Hi,<br/><br/>Task <b>#{{taskId}}</b> for room unit <b>{{roomUnitId}}</b> is now in progress.', TRUE, NOW(), NOW()),

('HOUSEKEEPING_TASK_COMPLETED', 'IN_APP', 'Housekeeping Task Completed', 'Task #{{taskId}} for room unit {{roomUnitId}} has been completed.', TRUE, NOW(), NOW()),
('HOUSEKEEPING_TASK_COMPLETED', 'EMAIL', 'Housekeeping Task #{{taskId}} Completed', 'Hi,<br/><br/>Task <b>#{{taskId}}</b> for room unit <b>{{roomUnitId}}</b> has been completed.', TRUE, NOW(), NOW()),

('ROOM_READY', 'IN_APP', 'Room Ready', 'Room unit {{roomNumber}} is clean and ready for the next guest.', TRUE, NOW(), NOW()),
('ROOM_READY', 'EMAIL', 'Room {{roomNumber}} Is Ready', 'Hi,<br/><br/>Room unit <b>{{roomNumber}}</b> has been cleaned and is now available for the next guest.', TRUE, NOW(), NOW());
