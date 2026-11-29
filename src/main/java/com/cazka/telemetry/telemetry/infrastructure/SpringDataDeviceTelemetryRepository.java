package com.cazka.telemetry.telemetry.infrastructure;

import com.cazka.telemetry.telemetry.domain.ReadingType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataDeviceTelemetryRepository
        extends JpaRepository<DeviceTelemetryJpaEntity, Long> {

    List<DeviceTelemetryJpaEntity> findBySessionIdOrderByRecordedAtAsc(UUID sessionId);

    Optional<DeviceTelemetryJpaEntity> findFirstByDeviceIdAndReadingTypeAndRecordedAt(
            UUID deviceId, ReadingType readingType, Instant recordedAt);

    Optional<DeviceTelemetryJpaEntity> findFirstByDeviceIdOrderByRecordedAtDesc(UUID deviceId);

    Optional<DeviceTelemetryJpaEntity> findFirstBySessionIdAndReadingTypeOrderByRecordedAtDesc(
            UUID sessionId, ReadingType readingType);

    Optional<DeviceTelemetryJpaEntity> findFirstBySessionIdOrderByRecordedAtDesc(UUID sessionId);
}
