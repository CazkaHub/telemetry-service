package com.cazka.telemetry.telemetry.api.dto;

import com.cazka.telemetry.telemetry.domain.ReadingType;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class PowerCurvePointResponse {

    private final Long id;
    private final Instant recordedAt;
    private final BigDecimal voltageV;
    private final BigDecimal currentA;
    private final BigDecimal powerW;
    private final BigDecimal energyWh;
    private final ReadingType readingType;
}
