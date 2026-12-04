package com.cazka.telemetry;

import static org.assertj.core.api.Assertions.assertThat;

import com.cazka.telemetry.telemetry.domain.ReadingType;
import com.cazka.telemetry.telemetry.infrastructure.DeviceTelemetryJpaEntity;
import com.cazka.telemetry.telemetry.infrastructure.SpringDataDeviceTelemetryRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
class TelemetryPostgresTestcontainersTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:18-alpine")
                    .withDatabaseName("cazka")
                    .withUsername("cazka")
                    .withPassword("cazka");

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
        registry.add(
                "spring.sql.init.schema-locations",
                () -> "classpath:db/manual/001__create_device_telemetries.sql");
        registry.add("spring.sql.init.mode", () -> "always");
        registry.add("cazka.security.jwt.public-key", TestJwtSupport::publicKeyPem);
    }

    @Autowired private SpringDataDeviceTelemetryRepository repository;

    @Test
    void persistsAndQueriesTelemetryAgainstPostgres18ManualSchema() {
        UUID sessionId = UUID.randomUUID();
        DeviceTelemetryJpaEntity entity =
                DeviceTelemetryJpaEntity.builder()
                        .deviceId(UUID.randomUUID())
                        .lockerId(UUID.randomUUID())
                        .stationId(UUID.randomUUID())
                        .sessionId(sessionId)
                        .voltageV(new BigDecimal("221.35"))
                        .currentA(new BigDecimal("1.425"))
                        .powerW(new BigDecimal("315.42"))
                        .energyWh(new BigDecimal("12.50"))
                        .readingType(ReadingType.PERIODIC)
                        .recordedAt(Instant.parse("2026-05-01T12:00:00Z"))
                        .build();

        DeviceTelemetryJpaEntity saved = repository.save(entity);
        assertThat(saved.getId()).isNotNull();

        List<DeviceTelemetryJpaEntity> rows =
                repository.findBySessionIdOrderByRecordedAtAsc(sessionId);
        assertThat(rows).hasSize(1);
        assertThat(rows.getFirst().getVoltageV()).isEqualByComparingTo("221.35");
        assertThat(rows.getFirst().getCurrentA()).isEqualByComparingTo("1.425");
    }
}
