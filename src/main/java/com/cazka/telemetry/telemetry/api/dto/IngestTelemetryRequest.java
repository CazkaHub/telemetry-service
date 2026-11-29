package com.cazka.telemetry.telemetry.api.dto;

import com.cazka.telemetry.telemetry.domain.ReadingType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public class IngestTelemetryRequest {

    @NotNull(message = "deviceId wajib diisi")
    private UUID deviceId;

    private UUID lockerId;

    private UUID stationId;

    private UUID sessionId;

    @NotNull(message = "voltageV wajib diisi")
    @DecimalMin(value = "0.00", message = "voltageV tidak boleh negatif")
    private BigDecimal voltageV;

    @NotNull(message = "currentA wajib diisi")
    @DecimalMin(value = "0.000", message = "currentA tidak boleh negatif")
    private BigDecimal currentA;

    @NotNull(message = "powerW wajib diisi")
    @DecimalMin(value = "0.00", message = "powerW tidak boleh negatif")
    private BigDecimal powerW;

    @NotNull(message = "energyWh wajib diisi")
    @DecimalMin(value = "0.00", message = "energyWh tidak boleh negatif")
    private BigDecimal energyWh;

    private ReadingType readingType;

    private Instant recordedAt;

    public IngestTelemetryRequest() {}

    public UUID getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(UUID deviceId) {
        this.deviceId = deviceId;
    }

    public UUID getLockerId() {
        return lockerId;
    }

    public void setLockerId(UUID lockerId) {
        this.lockerId = lockerId;
    }

    public UUID getStationId() {
        return stationId;
    }

    public void setStationId(UUID stationId) {
        this.stationId = stationId;
    }

    public UUID getSessionId() {
        return sessionId;
    }

    public void setSessionId(UUID sessionId) {
        this.sessionId = sessionId;
    }

    public BigDecimal getVoltageV() {
        return voltageV;
    }

    public void setVoltageV(BigDecimal voltageV) {
        this.voltageV = voltageV;
    }

    public BigDecimal getCurrentA() {
        return currentA;
    }

    public void setCurrentA(BigDecimal currentA) {
        this.currentA = currentA;
    }

    public BigDecimal getPowerW() {
        return powerW;
    }

    public void setPowerW(BigDecimal powerW) {
        this.powerW = powerW;
    }

    public BigDecimal getEnergyWh() {
        return energyWh;
    }

    public void setEnergyWh(BigDecimal energyWh) {
        this.energyWh = energyWh;
    }

    public ReadingType getReadingType() {
        return readingType;
    }

    public void setReadingType(ReadingType readingType) {
        this.readingType = readingType;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }

    public void setRecordedAt(Instant recordedAt) {
        this.recordedAt = recordedAt;
    }
}
