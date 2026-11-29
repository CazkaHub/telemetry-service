-- ============================================================================
-- Migration: 001__create_device_telemetries.sql
-- Service:   telemetry-service
-- Database:  cazka (PostgreSQL 18)
-- Purpose:   Create Telemetry-owned table device_telemetries and ERD v0.4
--            indexes for electrical monitoring and power-curve queries.
--
-- Pre-checks (run manually before applying):
--   SELECT current_database(); -- expected: cazka
--   SELECT to_regclass('public.device_telemetries');
-- ============================================================================

BEGIN;

CREATE TABLE IF NOT EXISTS device_telemetries (
    id           BIGSERIAL                PRIMARY KEY,
    device_id    UUID                     NOT NULL,
    locker_id    UUID                     NOT NULL,
    station_id   UUID                     NOT NULL,
    session_id   UUID,
    voltage_v    NUMERIC(6, 2)            NOT NULL,
    current_a    NUMERIC(6, 3)            NOT NULL,
    power_w      NUMERIC(8, 2)            NOT NULL,
    energy_wh    NUMERIC(12, 2)           NOT NULL,
    reading_type VARCHAR(24)              NOT NULL DEFAULT 'PERIODIC',
    recorded_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT ck_device_telemetries_reading_type CHECK (
        reading_type IN ('PERIODIC', 'ENERGY_BASELINE', 'ENERGY_FINAL')
    ),
    CONSTRAINT ck_device_telemetries_non_negative CHECK (
        voltage_v >= 0
        AND current_a >= 0
        AND power_w >= 0
        AND energy_wh >= 0
    )
);

CREATE INDEX IF NOT EXISTS ix_device_telemetries_session_type_recorded
    ON device_telemetries (session_id, reading_type, recorded_at);

CREATE INDEX IF NOT EXISTS ix_device_telemetries_session_recorded
    ON device_telemetries (session_id, recorded_at);

CREATE INDEX IF NOT EXISTS ix_device_telemetries_locker_recorded
    ON device_telemetries (locker_id, recorded_at);

CREATE INDEX IF NOT EXISTS ix_device_telemetries_device_recorded
    ON device_telemetries (device_id, recorded_at);

COMMIT;

-- ============================================================================
-- Post-check validation queries:
--   SELECT table_name FROM information_schema.tables
--    WHERE table_schema = 'public' AND table_name = 'device_telemetries';
--
-- Rollback / Recovery Note (only if no operational data exists):
--   BEGIN;
--   DROP TABLE IF EXISTS device_telemetries;
--   COMMIT;
-- ============================================================================
