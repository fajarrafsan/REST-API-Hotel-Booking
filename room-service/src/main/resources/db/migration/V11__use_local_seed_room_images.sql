-- Replace only legacy demo hotlinks (no Cloudinary id/hash) with assets that
-- ship inside roomly-fe/public. Uploaded user images are intentionally kept.
WITH room_tiers AS (
    SELECT
        id,
        CASE
            WHEN LOWER(room_name) LIKE '%villa%'
              OR LOWER(room_name) LIKE '%bungalow%'
              OR LOWER(room_name) LIKE '%cottage%' THEN 'villa'
            WHEN LOWER(room_name) LIKE '%apartment%'
              OR LOWER(room_name) LIKE '%studio%'
              OR LOWER(room_name) LIKE '%loft%' THEN 'apartment'
            WHEN LOWER(room_name) LIKE '%presidential%'
              OR LOWER(room_name) LIKE '%suite%' THEN 'suite'
            WHEN LOWER(room_name) LIKE '%executive%' THEN 'executive'
            WHEN LOWER(room_name) LIKE '%deluxe%'
              OR LOWER(room_name) LIKE '%superior%'
              OR LOWER(room_name) LIKE '%premium%' THEN 'deluxe'
            ELSE 'standard'
        END AS tier
    FROM rooms
)
UPDATE room_images ri
SET image_url = '/images/seed/rooms/' || rt.tier || '-'
        || CASE WHEN ri.display_order = 1 THEN '1' ELSE '2' END || '.jpg',
    updated_at = CURRENT_TIMESTAMP
FROM room_tiers rt
WHERE ri.room_id = rt.id
  AND ri.public_id IS NULL
  AND ri.file_hash IS NULL
  AND ri.image_url LIKE 'https://images.unsplash.com/%';

-- Backfill either of the two expected demo gallery slots when a room has no
-- image at that position. This is additive and never removes uploaded images.
WITH room_tiers AS (
    SELECT
        id,
        room_name,
        CASE
            WHEN LOWER(room_name) LIKE '%villa%'
              OR LOWER(room_name) LIKE '%bungalow%'
              OR LOWER(room_name) LIKE '%cottage%' THEN 'villa'
            WHEN LOWER(room_name) LIKE '%apartment%'
              OR LOWER(room_name) LIKE '%studio%'
              OR LOWER(room_name) LIKE '%loft%' THEN 'apartment'
            WHEN LOWER(room_name) LIKE '%presidential%'
              OR LOWER(room_name) LIKE '%suite%' THEN 'suite'
            WHEN LOWER(room_name) LIKE '%executive%' THEN 'executive'
            WHEN LOWER(room_name) LIKE '%deluxe%'
              OR LOWER(room_name) LIKE '%superior%'
              OR LOWER(room_name) LIKE '%premium%' THEN 'deluxe'
            ELSE 'standard'
        END AS tier
    FROM rooms
    WHERE status <> 'DELETED'
),
slots(display_order, is_primary) AS (
    VALUES (1, TRUE), (2, FALSE)
)
INSERT INTO room_images (
    room_id, image_url, public_id, alt_text, display_order, is_primary,
    file_hash, created_at, updated_at
)
SELECT
    rt.id,
    '/images/seed/rooms/' || rt.tier || '-' || slots.display_order || '.jpg',
    NULL,
    rt.room_name || CASE WHEN slots.display_order = 1
        THEN ' — primary view'
        ELSE ' — alternate view'
    END,
    slots.display_order,
    slots.is_primary,
    NULL,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
FROM room_tiers rt
CROSS JOIN slots
WHERE NOT EXISTS (
    SELECT 1
    FROM room_images existing
    WHERE existing.room_id = rt.id
      AND existing.display_order = slots.display_order
);
