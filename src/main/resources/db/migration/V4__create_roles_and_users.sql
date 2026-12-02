-- 1. Fixed Roles Lookup Table
CREATE TABLE roles (
    id SMALLSERIAL PRIMARY KEY,
    code VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(50) NOT NULL,
    description VARCHAR(255)
);

-- Seed fixed college roles idempotently
INSERT INTO roles (code, name, description) VALUES
    ('ROLE_STUDENT', 'Student', 'View active routes, chronological stops, and live bus status'),
    ('ROLE_FACULTY', 'Faculty', 'View active routes, chronological stops, and live bus status'),
    ('ROLE_DRIVER', 'Driver', 'View routes/stops and manage assigned active trips and GPS tracking'),
    ('ROLE_COORDINATOR', 'Coordinator', 'Coordinate routes, stops, bus/driver assignments, and trip operations'),
    ('ROLE_DEPT_HEAD', 'Dept Head', 'Department-level oversight and management across transit operations')
ON CONFLICT (code) DO NOTHING;

-- 2. Users Table referencing roles(id)
CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role_id SMALLINT NOT NULL REFERENCES roles(id),
    driver_id BIGINT UNIQUE REFERENCES drivers(id) ON DELETE SET NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    account_locked BOOLEAN NOT NULL DEFAULT FALSE,
    token_version INT NOT NULL DEFAULT 0,
    failed_login_attempts INT NOT NULL DEFAULT 0,
    locked_until TIMESTAMP,
    last_login_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_users_email ON users (email);
CREATE INDEX idx_users_role_id ON users (role_id);

-- 3. Rotating Refresh Tokens Table (stores SHA-256 hash of refresh token)
CREATE TABLE refresh_tokens (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMP NOT NULL,
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_refresh_tokens_user_id ON refresh_tokens (user_id);