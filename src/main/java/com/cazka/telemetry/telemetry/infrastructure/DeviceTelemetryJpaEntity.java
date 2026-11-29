package com.cazka.telemetry.telemetry.infrastructure;

import com.cazka.telemetry.telemetry.domain.ReadingType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "device_telemetries")
public class DeviceTelemetryJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "device_id", nullable = false)
    private UUID deviceId;

    @Column(name = "locker_id", nullable = false)
    private UUID lockerId;

    @Column(name = "station_id", nullable = false)
    private UUID stationId;

    @Column(name = "session_id")
    private UUID sessionId;

    @Column(name = "voltage_v", nullable = false, precision = 6, scale = 2)
    private BigDecimal voltageV;

    @Column(name = "current_a", nullable = false, precision = 6, scale = 3)
    private BigDecimal currentA;

    @Column(name = "power_w", nullable = false, precision = 8, scale = 2)
    private BigDecimal powerW;

    @Column(name = "energy_wh", nullable = false, precision = 12, scale = 2)
    private BigDecimal energyWh;

    @Enumerated(EnumType.STRING)
    @Column(name = "reading_type", nullable = false, length = 24)
    private ReadingType readingType;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt;

    public DeviceTelemetryJpaEntity() {}

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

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
