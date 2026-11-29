# CAZKA — Telemetry Service Actual Implementation (v1.0)

## 1. Service Identity & Runtime Baseline
- **Service Name**: `telemetry-service`
- **Root Package**: `com.cazka.telemetry`
- **Default Port**: `8088` (configured in `Infrastructure/config/telemetry-service.yml`)
- **Stack**: Java 25 (`-Dmaven.compiler.release=23` locally on JDK 23), Spring Boot `4.1.1`, Spring Cloud `2025.1.5`, Spring Data JPA + PostgreSQL 18 (`ddl-auto: validate`), Spring Security (stateless RS256 JWT via Nimbus JOSE + JWT), Spotless Google Java Format AOSP (`3.11.0`).
- **Config Server Profiles**: `postgres`, `jwt`, `observability` (YAML list in `src/main/resources/application.yml`, importing `configserver:${CAZKA_CONFIG_SERVER_URI:http://localhost:8888}`).
- **Logging**: Dual-mode `logback-spring.xml` — plain text console for local (`!prod & !aws`) and JSON `LogstashEncoder` for deploy (`prod,aws`), with `X-Request-Id` MDC correlation (`RequestCorrelationConfiguration`).

## 2. Database Ownership & Manual Migration
- **Owned Table**: `device_telemetries` in PostgreSQL 18 database `cazka` (logical ownership only; zero cross-service DB queries).
- **Migration Script**: `src/main/resources/db/manual/001__create_device_telemetries.sql` (applied manually; verified against PostgreSQL 18.4 with `ddl-auto: validate`).
- **Columns & Precision**:
  - `id BIGSERIAL PRIMARY KEY`
  - `device_id UUID NOT NULL`, `locker_id UUID NOT NULL`, `station_id UUID NOT NULL`, `session_id UUID` (nullable)
  - `voltage_v NUMERIC(6,2) NOT NULL`, `current_a NUMERIC(6,3) NOT NULL`, `power_w NUMERIC(8,2) NOT NULL`, `energy_wh NUMERIC(12,2) NOT NULL`
  - `reading_type VARCHAR(24) NOT NULL DEFAULT 'PERIODIC'` (`CHECK` constraint: `'PERIODIC'`, `'ENERGY_BASELINE'`, `'ENERGY_FINAL'`)
  - `recorded_at TIMESTAMP WITH TIME ZONE NOT NULL`
  - Non-negative `CHECK` constraint across all 4 electrical metrics.
- **Indexes**:
  - `ix_device_telemetries_session_type_recorded (session_id, reading_type, recorded_at)`
  - `ix_device_telemetries_session_recorded (session_id, recorded_at)`
  - `ix_device_telemetries_locker_recorded (locker_id, recorded_at)`
  - `ix_device_telemetries_device_recorded (device_id, recorded_at)`

## 3. Implemented APIs & Internal Contracts

### External REST API (JWT RS256: `OWNER` or `OPERATOR`)
| ID | Method & Path | Description | Response / Error Codes |
| :--- | :--- | :--- | :--- |
| `API-TEL-01` | `GET /api/v1/telemetry/sessions/{sessionId}/power-curve` | Returns chronological time-series (`recorded_at ASC`) of `voltageV`, `currentA`, `powerW`, `energyWh`, `readingType`, and `recordedAt` for a charging session. | `200 TELEMETRY_POWER_CURVE_RETRIEVED`, `401 ERR_UNAUTHORIZED`, `403 ERR_FORBIDDEN_ROLE`, `404 ERR_TELEMETRY_NOT_FOUND` |

### Internal REST APIs (`/internal/v1/**`, VPC/internal network)
| Endpoint | Method & Path | Description | Response / Error Codes |
| :--- | :--- | :--- | :--- |
| Ingest Telemetry | `POST /internal/v1/telemetry/ingest` | Ingests a normalized reading from `core-service` / IoT worker. Validates non-negative & column upper bounds, optionally resolves `lockerId`/`stationId` via `INT-REG-01` (rejecting `REVOKED` devices with `403 ERR_DEVICE_REVOKED`), deduplicates replays on `(deviceId, readingType, recordedAt)`, flags cumulative meter decreases (`energyAnomaly: true`) without mutating raw `energyWh`, and preserves original `recordedAt`. | `201 TELEMETRY_INGESTED`, `200 TELEMETRY_DUPLICATE_IGNORED`, `400 ERR_VALIDATION_FAILED`, `403 ERR_DEVICE_REVOKED`, `422 ERR_DEVICE_CONTEXT_INCOMPLETE` |
| Latest Session Reading | `GET /internal/v1/telemetry/sessions/{sessionId}/latest-reading?readingType=` | Returns the most recent reading for `sessionId` (optionally filtered by `readingType`) for `session-service` / `core-service` energy reconciliation. | `200 TELEMETRY_LATEST_RETRIEVED`, `404 ERR_TELEMETRY_NOT_FOUND` |

### Outbound Integration
- **`INT-REG-01`** (`RegistryContextHttpAdapter` implementing `ResolveDeviceContextPort`): Calls `GET {cazka.telemetry.device-registry-base-url}/internal/v1/devices/{deviceId}/context` with `X-Request-Id` propagation whenever `lockerId` or `stationId` is omitted from an ingest payload.

### Explicitly Dropped Scope (Verified Absent)
- `API-TEL-02` / `API-TEL-03` (`/api/v1/telemetry/thresholds`) — **not implemented**; requests return `404 ERR_NOT_FOUND` via `GlobalExceptionHandler` (`NoResourceFoundException`).
- `FULL_BATTERY`, `NO_LOAD`, `loadStatus`, `minCurrentThresholdA`, `isBelowThreshold` — **not implemented** anywhere in domain, DTOs, or DB schema.

## 4. Verification Summary
- **Maven & Spotless**: `mvnw.cmd -f telemetry-service\pom.xml spotless:apply clean verify "-Dmaven.compiler.release=23"` -> **BUILD SUCCESS** (5/5 H2 + MockMvc tests PASS, 1 PostgreSQL 18 Testcontainers test skipped when Docker unavailable; 29 Java files Spotless-clean).
- **Config Server**: `mvnw.cmd -f Infrastructure\pom.xml test "-Dmaven.compiler.release=23"` -> **2/2 PASS**.
- **Hygiene Scan**: 0 hits for `System.out`, `public record `, `FULL_BATTERY`, `NO_LOAD`, `minCurrentThreshold`, `isBelowThreshold`, `loadStatus`.
- **Live Local Verification**: Applied `001__create_device_telemetries.sql` to PostgreSQL 18.4 (`cazka`), started Config Server (`8888`) + `telemetry-service` (`8088`), executed end-to-end smoke test -> **9/9 PASS**.
