package com.cazka.telemetry.telemetry.api.dto;

import com.cazka.telemetry.telemetry.domain.ReadingType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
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
}
