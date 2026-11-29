-- 1. Drivers Profile
CREATE TABLE drivers (
    id BIGSERIAL PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    phone_number VARCHAR(15) UNIQUE NOT NULL,
    license_number VARCHAR(50) UNIQUE NOT NULL,
    active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 2. Buses
CREATE TABLE buses (
    id BIGSERIAL PRIMARY KEY,
    bus_number VARCHAR(20) UNIQUE NOT NULL,
    registration_plate VARCHAR(20) UNIQUE NOT NULL,
    capacity INT NOT NULL,
    assigned_driver_id BIGINT REFERENCES drivers(id)
);

-- 3. Routes
CREATE TABLE routes (
    id BIGSERIAL PRIMARY KEY,
    route_code VARCHAR(20) UNIQUE NOT NULL,
    route_name VARCHAR(100) NOT NULL,
    active BOOLEAN DEFAULT TRUE
);

-- 4. Route Stops (lat, lng, order, scheduled timing)
CREATE TABLE route_stops (
    id BIGSERIAL PRIMARY KEY,
    route_id BIGINT NOT NULL REFERENCES routes(id) ON DELETE CASCADE,
    stop_name VARCHAR(100) NOT NULL,
    stop_order INT NOT NULL,
    latitude DOUBLE PRECISION NOT NULL,
    longitude DOUBLE PRECISION NOT NULL,
    scheduled_time TIME NOT NULL,
    UNIQUE (route_id, stop_order)
);

-- 5. Active Trips (driver starts bus + turns on GPS)
CREATE TABLE trips (
    id BIGSERIAL PRIMARY KEY,
    bus_id BIGINT NOT NULL REFERENCES buses(id),
    driver_id BIGINT NOT NULL REFERENCES drivers(id),
    route_id BIGINT NOT NULL REFERENCES routes(id),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    gps_enabled BOOLEAN DEFAULT TRUE,
    started_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ended_at TIMESTAMP
);