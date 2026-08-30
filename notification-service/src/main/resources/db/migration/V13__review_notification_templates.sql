-- Review moderation events are user-facing in-app updates for the review author.
-- They intentionally remain out of the customer email allowlist.

INSERT INTO notification_templates
    (event_type, channel, title_template, message_template, is_active, created_at, updated_at)
VALUES
    ('REVIEW_CREATED', 'IN_APP',
     'Review submitted',
     'Your {{rating}}-star review {{reviewCode}} was submitted successfully.',
     TRUE, NOW(), NOW()),
    ('REVIEW_HIDDEN', 'IN_APP',
     'Review hidden',
     'Your review {{reviewCode}} has been hidden by a moderator.',
     TRUE, NOW(), NOW()),
    ('REVIEW_DELETED', 'IN_APP',
     'Review removed',
     'Your review {{reviewCode}} has been removed by a moderator.',
     TRUE, NOW(), NOW())
ON CONFLICT (event_type, channel) DO UPDATE SET
    title_template = EXCLUDED.title_template,
    message_template = EXCLUDED.message_template,
    is_active = TRUE,
    updated_at = NOW();
