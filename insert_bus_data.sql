-- 1. Driver Profile
INSERT INTO drivers (full_name, phone_number, license_number, active)
VALUES ('Ravi', '8893728766', '89234', TRUE);

-- 2. Bus
INSERT INTO buses (bus_number, registration_plate, capacity, assigned_driver_id)
VALUES (
    '4',
    'TN.08.BA.2345',
    44,
    (SELECT id FROM drivers WHERE phone_number = '8893728766')
);

-- 3. Route
INSERT INTO routes (route_code, route_name, active)
VALUES ('4', 'Egmore', TRUE);

-- 4. Route Stops (distinct Chennai coordinates + morning schedule)
INSERT INTO route_stops (route_id, stop_name, stop_order, latitude, longitude, scheduled_time)
VALUES
    ((SELECT id FROM routes WHERE route_code = '4'), 'Egmore',      1, 13.0732, 80.2609, '07:00:00'),
    ((SELECT id FROM routes WHERE route_code = '4'), 'Nehru Park',  2, 13.0785, 80.2500, '07:10:00'),
    ((SELECT id FROM routes WHERE route_code = '4'), 'Anna Nagar',  3, 13.0850, 80.2101, '07:25:00'),
    ((SELECT id FROM routes WHERE route_code = '4'), 'K4',          4, 13.0902, 80.2078, '07:32:00'),
    ((SELECT id FROM routes WHERE route_code = '4'), 'Villivakkam', 5, 13.1086, 80.2061, '07:42:00'),
    ((SELECT id FROM routes WHERE route_code = '4'), 'Retteri',     6, 13.1286, 80.2065, '07:55:00');

-- 5. Active Trip (Bus 4 started by Ravi on Route 4 with GPS on)
INSERT INTO trips (bus_id, driver_id, route_id, status, gps_enabled)
VALUES (
    (SELECT id FROM buses WHERE bus_number = '4'),
    (SELECT id FROM drivers WHERE phone_number = '8893728766'),
    (SELECT id FROM routes WHERE route_code = '4'),
    'ACTIVE',
    TRUE
);