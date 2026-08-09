ALTER TABLE hotels
    ADD COLUMN property_type VARCHAR(50) NOT NULL DEFAULT 'HOTEL';

CREATE INDEX idx_hotels_property_type ON hotels(property_type);
