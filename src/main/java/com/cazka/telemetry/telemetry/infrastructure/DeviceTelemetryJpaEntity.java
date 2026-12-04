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
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "device_telemetries")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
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
}
