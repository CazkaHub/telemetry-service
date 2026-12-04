package com.cazka.telemetry.telemetry.api.dto;

import com.cazka.telemetry.telemetry.domain.ReadingType;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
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
}
