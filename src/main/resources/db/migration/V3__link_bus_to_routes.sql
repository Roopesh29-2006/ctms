ALTER TABLE routes
    ADD COLUMN bus_id BIGINT REFERENCES buses(id);

UPDATE routes
SET bus_id = (SELECT id FROM buses WHERE bus_number = '4')
WHERE route_code = '4';
