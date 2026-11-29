package com.cazka.telemetry.telemetry.api.dto;

import com.cazka.telemetry.telemetry.domain.ReadingType;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class IngestTelemetryResponse {

    private final Long id;
    private final UUID deviceId;
    private final UUID lockerId;
    private final UUID stationId;
    private final UUID sessionId;
    private final BigDecimal voltageV;
    private final BigDecimal currentA;
    private final BigDecimal powerW;
    private final BigDecimal energyWh;
    private final ReadingType readingType;
    private final Instant recordedAt;
    private final boolean duplicate;
    private final boolean energyAnomaly;

    public IngestTelemetryResponse(
            Long id,
            UUID deviceId,
            UUID lockerId,
            UUID stationId,
            UUID sessionId,
            BigDecimal voltageV,
            BigDecimal currentA,
            BigDecimal powerW,
            BigDecimal energyWh,
            ReadingType readingType,
            Instant recordedAt,
            boolean duplicate,
            boolean energyAnomaly) {
        this.id = id;
        this.deviceId = deviceId;
        this.lockerId = lockerId;
        this.stationId = stationId;
        this.sessionId = sessionId;
        this.voltageV = voltageV;
        this.currentA = currentA;
        this.powerW = powerW;
        this.energyWh = energyWh;
        this.readingType = readingType;
        this.recordedAt = recordedAt;
        this.duplicate = duplicate;
        this.energyAnomaly = energyAnomaly;
    }

    public Long getId() {
        return id;
    }

    public UUID getDeviceId() {
        return deviceId;
    }

    public UUID getLockerId() {
        return lockerId;
    }

    public UUID getStationId() {
        return stationId;
    }

    public UUID getSessionId() {
        return sessionId;
    }

    public BigDecimal getVoltageV() {
        return voltageV;
    }

    public BigDecimal getCurrentA() {
        return currentA;
    }

    public BigDecimal getPowerW() {
        return powerW;
    }

    public BigDecimal getEnergyWh() {
        return energyWh;
    }

    public ReadingType getReadingType() {
        return readingType;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }

    public boolean isDuplicate() {
        return duplicate;
    }

    public boolean isEnergyAnomaly() {
        return energyAnomaly;
    }
}
