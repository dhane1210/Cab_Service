ALTER TABLE booking
    ADD COLUMN pickup_latitude DOUBLE,
    ADD COLUMN pickup_longitude DOUBLE,
    ADD CONSTRAINT booking_pickup_coordinates CHECK (
        (pickup_latitude IS NULL AND pickup_longitude IS NULL)
        OR (pickup_latitude IS NOT NULL AND pickup_longitude IS NOT NULL
            AND pickup_latitude BETWEEN -90 AND 90
            AND pickup_longitude > -180 AND pickup_longitude <= 180)
    );
