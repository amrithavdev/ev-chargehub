-- =====================================================================
-- EV ChargeHub — Initial Database Migration
-- File: database/schema/V1__init.sql
-- Target: MySQL Community Server 8.4.13, InnoDB, utf8mb4_0900_ai_ci
--
-- SAFETY NOTE: CREATE TABLE statements below do NOT use IF NOT EXISTS.
-- If any table already exists, this script will fail with a clear error
-- at that exact statement rather than silently skipping it. Because each
-- CREATE TABLE commits independently, a failure partway through leaves
-- the tables created so far in place. Do not re-run this file after a
-- failure — inspect the actual database state first (SHOW TABLES;
-- SHOW CREATE TABLE <name>;) before taking any corrective action.
--
-- This script never drops, truncates, or resets anything, and never
-- touches the MySQL data directory directly.
-- =====================================================================

CREATE DATABASE IF NOT EXISTS ev_chargehub
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

USE ev_chargehub;

-- ---------------------------------------------------------------------
-- 1. users
-- PDF fields: user_id, name, email, password_hash, phone, role, status
-- ---------------------------------------------------------------------
CREATE TABLE users (
    user_id         BIGINT          NOT NULL AUTO_INCREMENT,
    name            VARCHAR(100)    NOT NULL,
    email           VARCHAR(150)    NOT NULL,
    password_hash   VARCHAR(255)    NOT NULL,              -- BCrypt hash written by Spring Boot
    phone           VARCHAR(20)     NULL,
    role            ENUM('EV_USER','ADMIN') NOT NULL DEFAULT 'EV_USER',
    status          ENUM('ACTIVE','SUSPENDED') NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id),
    CONSTRAINT uq_users_email UNIQUE (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- 2. vehicles
-- PDF fields: vehicle_id, user_id, make, model, battery_kwh, connector_type
-- ---------------------------------------------------------------------
CREATE TABLE vehicles (
    vehicle_id      BIGINT          NOT NULL AUTO_INCREMENT,
    user_id         BIGINT          NOT NULL,
    make            VARCHAR(50)     NOT NULL,
    model           VARCHAR(50)     NOT NULL,
    battery_kwh     DECIMAL(6,2)    NOT NULL,
    connector_type  VARCHAR(30)     NOT NULL,
    created_at      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (vehicle_id),
    CONSTRAINT uq_vehicles_user_vehicle UNIQUE (user_id, vehicle_id),
    CONSTRAINT chk_vehicles_battery_positive CHECK (battery_kwh > 0),
    CONSTRAINT fk_vehicles_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- 3. stations
-- PDF fields: station_id, name, address, city, latitude, longitude,
--             opening_hours, status
-- ---------------------------------------------------------------------
CREATE TABLE stations (
    station_id      BIGINT          NOT NULL AUTO_INCREMENT,
    name            VARCHAR(150)    NOT NULL,
    address         VARCHAR(255)    NOT NULL,
    city            VARCHAR(100)    NOT NULL,
    latitude        DECIMAL(10,7)   NOT NULL,
    longitude       DECIMAL(10,7)   NOT NULL,
    opening_hours   VARCHAR(100)    NOT NULL,
    status          ENUM('ACTIVE','MAINTENANCE','INACTIVE') NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (station_id),
    KEY idx_stations_city (city)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- 4. chargers
-- PDF fields: charger_id, station_id, connector_type, power_kw,
--             tariff_per_kwh, status
-- ---------------------------------------------------------------------
CREATE TABLE chargers (
    charger_id      BIGINT          NOT NULL AUTO_INCREMENT,
    station_id      BIGINT          NOT NULL,
    connector_type  VARCHAR(30)     NOT NULL,
    power_kw        DECIMAL(6,2)    NOT NULL,
    tariff_per_kwh  DECIMAL(8,2)    NOT NULL,
    status          ENUM('ACTIVE','MAINTENANCE','INACTIVE') NOT NULL DEFAULT 'ACTIVE',
    PRIMARY KEY (charger_id),
    CONSTRAINT chk_chargers_power_positive  CHECK (power_kw > 0),
    CONSTRAINT chk_chargers_tariff_positive CHECK (tariff_per_kwh > 0),
    CONSTRAINT fk_chargers_station
        FOREIGN KEY (station_id) REFERENCES stations (station_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    KEY idx_chargers_station (station_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- 5. bookings
-- PDF fields: booking_id, user_id, vehicle_id, charger_id, start_time,
--             end_time, estimated_kwh, estimated_cost, status
-- Approved addition: tariff_per_kwh_at_booking
--
-- Booking overlap is NOT enforced by anything in this table. MySQL has
-- no general range-exclusion constraint. The guarantee must come from
-- the Spring Boot booking service:
--   1. BEGIN transaction.
--   2. SELECT ... FROM chargers WHERE charger_id = ? FOR UPDATE.
--   3. Verify chargers.status = 'ACTIVE'.
--   4. SELECT 1 FROM bookings WHERE charger_id = ? AND status = 'CONFIRMED'
--      AND start_time < :requested_end AND end_time > :requested_start.
--   5. INSERT the new booking only if step 4 returns no rows.
--   6. COMMIT.
-- ---------------------------------------------------------------------
CREATE TABLE bookings (
    booking_id                  BIGINT          NOT NULL AUTO_INCREMENT,
    user_id                     BIGINT          NOT NULL,
    vehicle_id                  BIGINT          NOT NULL,
    charger_id                  BIGINT          NOT NULL,
    start_time                  DATETIME        NOT NULL,
    end_time                    DATETIME        NOT NULL,
    estimated_kwh                DECIMAL(8,2)   NOT NULL,
    estimated_cost               DECIMAL(10,2)  NOT NULL,
    tariff_per_kwh_at_booking    DECIMAL(8,2)   NOT NULL,
    status                       ENUM('CONFIRMED','CANCELLED','COMPLETED') NOT NULL DEFAULT 'CONFIRMED',
    created_at                   TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (booking_id),
    CONSTRAINT chk_bookings_end_after_start CHECK (end_time > start_time),
    CONSTRAINT chk_bookings_kwh_positive    CHECK (estimated_kwh > 0),
    CONSTRAINT chk_bookings_cost_nonneg     CHECK (estimated_cost >= 0),
    CONSTRAINT fk_bookings_vehicle_owner
        FOREIGN KEY (user_id, vehicle_id) REFERENCES vehicles (user_id, vehicle_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_bookings_charger
        FOREIGN KEY (charger_id) REFERENCES chargers (charger_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    KEY idx_bookings_charger_time (charger_id, start_time, end_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- 6. charging_sessions
-- PDF fields: session_id, booking_id, actual_kwh, actual_cost,
--             started_at, ended_at
-- Approved addition: completed_by
-- ---------------------------------------------------------------------
CREATE TABLE charging_sessions (
    session_id      BIGINT          NOT NULL AUTO_INCREMENT,
    booking_id      BIGINT          NOT NULL,
    actual_kwh      DECIMAL(8,2)    NULL,
    actual_cost     DECIMAL(10,2)   NULL,
    started_at      DATETIME        NOT NULL,
    ended_at        DATETIME        NOT NULL,
    completed_by    BIGINT          NOT NULL,
    created_at      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (session_id),
    CONSTRAINT uq_charging_sessions_booking UNIQUE (booking_id),
    CONSTRAINT chk_sessions_ended_after_started CHECK (ended_at > started_at),
    CONSTRAINT chk_sessions_kwh_nonneg  CHECK (actual_kwh  IS NULL OR actual_kwh  >= 0),
    CONSTRAINT chk_sessions_cost_nonneg CHECK (actual_cost IS NULL OR actual_cost >= 0),
    CONSTRAINT fk_sessions_booking
        FOREIGN KEY (booking_id) REFERENCES bookings (booking_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_sessions_completed_by
        FOREIGN KEY (completed_by) REFERENCES users (user_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    KEY idx_sessions_completed_by (completed_by)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
-- NOTE: the schema cannot verify completed_by refers to a user with
-- role = 'ADMIN'. Spring Boot must check this, and must insert this row
-- and update bookings.status to COMPLETED in the same transaction.

-- ---------------------------------------------------------------------
-- 7. service_tickets
-- PDF fields: ticket_id, user_id, station_id, subject, description,
--             priority, status, created_at
-- ---------------------------------------------------------------------
CREATE TABLE service_tickets (
    ticket_id       BIGINT          NOT NULL AUTO_INCREMENT,
    user_id         BIGINT          NOT NULL,
    station_id      BIGINT          NULL,
    subject         VARCHAR(150)    NOT NULL,
    description     TEXT            NOT NULL,
    priority        ENUM('LOW','MEDIUM','HIGH') NOT NULL DEFAULT 'MEDIUM',
    status          ENUM('OPEN','IN_PROGRESS','RESOLVED','CLOSED') NOT NULL DEFAULT 'OPEN',
    created_at      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (ticket_id),
    CONSTRAINT fk_tickets_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_tickets_station
        FOREIGN KEY (station_id) REFERENCES stations (station_id)
        ON DELETE SET NULL ON UPDATE RESTRICT,
    KEY idx_tickets_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- 8. notifications
-- PDF fields: notification_id, user_id, message, channel, sent_status,
--             created_at
-- Approved additions: claim_token, claim_lease_expires_at, attempt_count
-- ---------------------------------------------------------------------
CREATE TABLE notifications (
    notification_id          BIGINT          NOT NULL AUTO_INCREMENT,
    user_id                   BIGINT          NOT NULL,
    message                   VARCHAR(500)    NOT NULL,
    channel                   ENUM('LOG')     NOT NULL DEFAULT 'LOG',
    sent_status               ENUM('PENDING','PROCESSING','SENT','FAILED') NOT NULL DEFAULT 'PENDING',
    claim_token               CHAR(36)        NULL,
    claim_lease_expires_at    DATETIME(3)     NULL,
    attempt_count             SMALLINT UNSIGNED NOT NULL DEFAULT 0,
    created_at                TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (notification_id),
    CONSTRAINT fk_notifications_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    KEY idx_notifications_claim (sent_status, claim_lease_expires_at, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;