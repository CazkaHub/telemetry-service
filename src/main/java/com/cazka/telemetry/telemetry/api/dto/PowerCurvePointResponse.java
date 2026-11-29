package com.cazka.telemetry.telemetry.api.dto;

import com.cazka.telemetry.telemetry.domain.ReadingType;
import java.math.BigDecimal;
import java.time.Instant;

public class PowerCurvePointResponse {

    private final Long id;
    private final Instant recordedAt;
    private final BigDecimal voltageV;
    private final BigDecimal currentA;
    private final BigDecimal powerW;
    private final BigDecimal energyWh;
    private final ReadingType readingType;

    public PowerCurvePointResponse(
            Long id,
            Instant recordedAt,
            BigDecimal voltageV,
            BigDecimal currentA,
            BigDecimal powerW,
            BigDecimal energyWh,
            ReadingType readingType) {
        this.id = id;
        this.recordedAt = recordedAt;
        this.voltageV = voltageV;
        this.currentA = currentA;
        this.powerW = powerW;
        this.energyWh = energyWh;
        this.readingType = readingType;
    }

    public Long getId() {
        return id;
    }

    public Instant getRecordedAt() {
        return recordedAt;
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
}
