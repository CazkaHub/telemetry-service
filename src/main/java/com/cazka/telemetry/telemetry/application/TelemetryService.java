package com.cazka.telemetry.telemetry.application;

import com.cazka.telemetry.common.error.TelemetryException;
import com.cazka.telemetry.telemetry.api.dto.IngestTelemetryRequest;
import com.cazka.telemetry.telemetry.api.dto.IngestTelemetryResponse;
import com.cazka.telemetry.telemetry.api.dto.PowerCurvePointResponse;
import com.cazka.telemetry.telemetry.api.dto.PowerCurveResponse;
import com.cazka.telemetry.telemetry.domain.DeviceContext;
import com.cazka.telemetry.telemetry.domain.ReadingType;
import com.cazka.telemetry.telemetry.domain.ResolveDeviceContextPort;
import com.cazka.telemetry.telemetry.infrastructure.DeviceTelemetryJpaEntity;
import com.cazka.telemetry.telemetry.infrastructure.SpringDataDeviceTelemetryRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class TelemetryService {

    private static final BigDecimal MAX_VOLTAGE_V = new BigDecimal("9999.99");
    private static final BigDecimal MAX_CURRENT_A = new BigDecimal("999.999");
    private static final BigDecimal MAX_POWER_W = new BigDecimal("999999.99");
    private static final BigDecimal MAX_ENERGY_WH = new BigDecimal("9999999999.99");

    private final SpringDataDeviceTelemetryRepository repository;
    private final ResolveDeviceContextPort resolveDeviceContextPort;
    private final Clock clock;

    @Transactional
    public IngestTelemetryResponse ingest(IngestTelemetryRequest request) {
        BigDecimal voltageV = validateAndScale("voltageV", request.getVoltageV(), MAX_VOLTAGE_V, 2);
        BigDecimal currentA = validateAndScale("currentA", request.getCurrentA(), MAX_CURRENT_A, 3);
        BigDecimal powerW = validateAndScale("powerW", request.getPowerW(), MAX_POWER_W, 2);
        BigDecimal energyWh = validateAndScale("energyWh", request.getEnergyWh(), MAX_ENERGY_WH, 2);

        ReadingType readingType =
                request.getReadingType() != null ? request.getReadingType() : ReadingType.PERIODIC;
        Instant recordedAt =
                request.getRecordedAt() != null ? request.getRecordedAt() : clock.instant();

        UUID lockerId = request.getLockerId();
        UUID stationId = request.getStationId();

        if (lockerId == null || stationId == null) {
            DeviceContext context = resolveDeviceContextPort.resolve(request.getDeviceId());
            if (context.isRevoked()) {
                throw new TelemetryException(
                        "ERR_DEVICE_REVOKED",
                        "Perangkat dalam status REVOKED tidak dapat mengirim telemetri",
                        HttpStatus.FORBIDDEN);
            }
            if (lockerId == null) {
                lockerId = context.getLockerId();
            }
            if (stationId == null) {
                stationId = context.getStationId();
            }
        }

        if (lockerId == null || stationId == null) {
            throw new TelemetryException(
                    "ERR_DEVICE_CONTEXT_INCOMPLETE",
                    "Konteks lockerId dan stationId perangkat tidak lengkap",
                    HttpStatus.UNPROCESSABLE_ENTITY);
        }

        Optional<DeviceTelemetryJpaEntity> duplicate =
                repository.findFirstByDeviceIdAndReadingTypeAndRecordedAt(
                        request.getDeviceId(), readingType, recordedAt);
        if (duplicate.isPresent()) {
            log.info(
                    "Duplicate telemetry replay ignored: deviceId={}, readingType={}, recordedAt={}",
                    request.getDeviceId(),
                    readingType,
                    recordedAt);
            return toIngestResponse(duplicate.get(), true, false);
        }

        boolean energyAnomaly = false;
        Optional<DeviceTelemetryJpaEntity> latestForDevice =
                repository.findFirstByDeviceIdOrderByRecordedAtDesc(request.getDeviceId());
        if (latestForDevice.isPresent()) {
            DeviceTelemetryJpaEntity previous = latestForDevice.get();
            if (previous.getRecordedAt().isBefore(recordedAt)
                    && energyWh.compareTo(previous.getEnergyWh()) < 0) {
                energyAnomaly = true;
                log.warn(
                        "Energy meter decrease detected (preserving raw value): deviceId={}, sessionId={}, previousEnergyWh={}, currentEnergyWh={}",
                        request.getDeviceId(),
                        request.getSessionId(),
                        previous.getEnergyWh(),
                        energyWh);
            }
        }

        DeviceTelemetryJpaEntity entity =
                DeviceTelemetryJpaEntity.builder()
                        .deviceId(request.getDeviceId())
                        .lockerId(lockerId)
                        .stationId(stationId)
                        .sessionId(request.getSessionId())
                        .voltageV(voltageV)
                        .currentA(currentA)
                        .powerW(powerW)
                        .energyWh(energyWh)
                        .readingType(readingType)
                        .recordedAt(recordedAt)
                        .build();

        DeviceTelemetryJpaEntity saved = repository.save(entity);
        return toIngestResponse(saved, false, energyAnomaly);
    }

    @Transactional(readOnly = true)
    public PowerCurveResponse getPowerCurve(UUID sessionId) {
        List<DeviceTelemetryJpaEntity> rows =
                repository.findBySessionIdOrderByRecordedAtAsc(sessionId);
        if (rows.isEmpty()) {
            throw new TelemetryException(
                    "ERR_TELEMETRY_NOT_FOUND",
                    "Data telemetri untuk sesi tidak ditemukan",
                    HttpStatus.NOT_FOUND);
        }
        List<PowerCurvePointResponse> points =
                rows.stream()
                        .map(row ->
                                PowerCurvePointResponse.builder()
                                        .id(row.getId())
                                        .recordedAt(row.getRecordedAt())
                                        .voltageV(row.getVoltageV())
                                        .currentA(row.getCurrentA())
                                        .powerW(row.getPowerW())
                                        .energyWh(row.getEnergyWh())
                                        .readingType(row.getReadingType())
                                        .build())
                        .toList();
        return PowerCurveResponse.builder()
                .sessionId(sessionId)
                .totalPoints(points.size())
                .points(points)
                .build();
    }

    @Transactional(readOnly = true)
    public IngestTelemetryResponse getLatestReading(UUID sessionId, ReadingType readingType) {
        Optional<DeviceTelemetryJpaEntity> latest =
                readingType != null
                        ? repository.findFirstBySessionIdAndReadingTypeOrderByRecordedAtDesc(
                                sessionId, readingType)
                        : repository.findFirstBySessionIdOrderByRecordedAtDesc(sessionId);

        DeviceTelemetryJpaEntity row =
                latest.orElseThrow(() ->
                        new TelemetryException(
                                "ERR_TELEMETRY_NOT_FOUND",
                                "Data telemetri untuk sesi tidak ditemukan",
                                HttpStatus.NOT_FOUND));
        return toIngestResponse(row, false, false);
    }

    private BigDecimal validateAndScale(
            String fieldName, BigDecimal value, BigDecimal maxAllowed, int scale) {
        if (value == null || value.compareTo(BigDecimal.ZERO) < 0) {
            throw new TelemetryException(
                    "ERR_VALIDATION_FAILED",
                    fieldName + " harus bernilai non-negatif",
                    HttpStatus.BAD_REQUEST);
        }
        BigDecimal scaled = value.setScale(scale, RoundingMode.HALF_UP);
        if (scaled.compareTo(maxAllowed) > 0) {
            throw new TelemetryException(
                    "ERR_VALIDATION_FAILED",
                    fieldName + " melebihi batas maksimum " + maxAllowed,
                    HttpStatus.BAD_REQUEST);
        }
        return scaled;
    }

    private IngestTelemetryResponse toIngestResponse(
            DeviceTelemetryJpaEntity entity, boolean duplicate, boolean energyAnomaly) {
        return IngestTelemetryResponse.builder()
                .id(entity.getId())
                .deviceId(entity.getDeviceId())
                .lockerId(entity.getLockerId())
                .stationId(entity.getStationId())
                .sessionId(entity.getSessionId())
                .voltageV(entity.getVoltageV())
                .currentA(entity.getCurrentA())
                .powerW(entity.getPowerW())
                .energyWh(entity.getEnergyWh())
                .readingType(entity.getReadingType())
                .recordedAt(entity.getRecordedAt())
                .duplicate(duplicate)
                .energyAnomaly(energyAnomaly)
                .build();
    }
}
