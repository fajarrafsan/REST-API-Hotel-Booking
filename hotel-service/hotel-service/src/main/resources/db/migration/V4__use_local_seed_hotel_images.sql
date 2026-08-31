-- Keep the demo catalog self-contained. These URLs are served by the frontend
-- from roomly-fe/public and therefore work in both Vite development and builds.
WITH seed_images(hotel_name, image_url) AS (
    VALUES
        ('Hotel Mulia Senayan Jakarta', '/images/seed/hotels/mulia.jpg'),
        ('AYANA Resort Bali', '/images/seed/hotels/ayana.jpg'),
        ('Hotel Tentrem Yogyakarta', '/images/seed/hotels/tentrem.jpg'),
        ('JW Marriott Hotel Medan', '/images/seed/hotels/marriott-medan.jpg'),
        ('The Westin Surabaya', '/images/seed/hotels/westin-surabaya.jpg'),
        ('The Oberoi Beach Resort Lombok', '/images/seed/hotels/oberoi-lombok.jpg'),
        ('Plataran Borobudur Resort & Spa', '/images/seed/hotels/plataran-borobudur.jpg'),
        ('Aston Makassar Hotel & Convention Center', '/images/seed/hotels/aston-makassar.jpg'),
        ('Hotel Indonesia Kempinski Jakarta', '/images/seed/hotels/kempinski-jakarta.jpg'),
        ('Maya Ubud Resort & Spa', '/images/seed/hotels/maya-ubud.jpg')
)
UPDATE hotels h
SET thumbnail_url = s.image_url,
    updated_at = CURRENT_TIMESTAMP
FROM seed_images s
WHERE h.name = s.hotel_name
  AND (h.thumbnail_url IS NULL OR h.thumbnail_url LIKE 'https://images.unsplash.com/%');

WITH seed_images(hotel_name, image_url) AS (
    VALUES
        ('Hotel Mulia Senayan Jakarta', '/images/seed/hotels/mulia.jpg'),
        ('AYANA Resort Bali', '/images/seed/hotels/ayana.jpg'),
        ('Hotel Tentrem Yogyakarta', '/images/seed/hotels/tentrem.jpg'),
        ('JW Marriott Hotel Medan', '/images/seed/hotels/marriott-medan.jpg'),
        ('The Westin Surabaya', '/images/seed/hotels/westin-surabaya.jpg'),
        ('The Oberoi Beach Resort Lombok', '/images/seed/hotels/oberoi-lombok.jpg'),
        ('Plataran Borobudur Resort & Spa', '/images/seed/hotels/plataran-borobudur.jpg'),
        ('Aston Makassar Hotel & Convention Center', '/images/seed/hotels/aston-makassar.jpg'),
        ('Hotel Indonesia Kempinski Jakarta', '/images/seed/hotels/kempinski-jakarta.jpg'),
        ('Maya Ubud Resort & Spa', '/images/seed/hotels/maya-ubud.jpg')
)
INSERT INTO hotel_images (
    hotel_id, image_url, public_id, alt_text, display_order, is_primary,
    file_hash, created_at, updated_at
)
SELECT
    h.id,
    s.image_url,
    NULL,
    'Foto utama ' || h.name,
    1,
    TRUE,
    NULL,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
FROM hotels h
JOIN seed_images s ON s.hotel_name = h.name
WHERE NOT EXISTS (
    SELECT 1 FROM hotel_images hi WHERE hi.hotel_id = h.id
);
