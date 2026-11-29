package com.cazka.telemetry;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cazka.telemetry.telemetry.domain.DeviceContext;
import com.cazka.telemetry.telemetry.domain.ResolveDeviceContextPort;
import com.cazka.telemetry.telemetry.infrastructure.SpringDataDeviceTelemetryRepository;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class TelemetryIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private SpringDataDeviceTelemetryRepository repository;

    @MockitoBean private ResolveDeviceContextPort resolveDeviceContextPort;

    @DynamicPropertySource
    static void jwtProps(DynamicPropertyRegistry registry) {
        registry.add("cazka.security.jwt.public-key", TestJwtSupport::publicKeyPem);
    }

    @BeforeEach
    void setUp() {
        repository.deleteAll();
    }

    @Test
    void ingestEnrichesFromRegistryAndServesSortedPowerCurveAndLatestReading() throws Exception {
        UUID deviceId = UUID.randomUUID();
        UUID lockerId = UUID.randomUUID();
        UUID stationId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();

        when(resolveDeviceContextPort.resolve(deviceId))
                .thenReturn(new DeviceContext(deviceId, "ACTIVE", lockerId, stationId));

        String reading2 =
                """
                {
                  "deviceId": "%s",
                  "sessionId": "%s",
                  "voltageV": 220.45,
                  "currentA": 1.250,
                  "powerW": 275.56,
                  "energyWh": 102.30,
                  "readingType": "PERIODIC",
                  "recordedAt": "2026-05-01T10:05:00Z"
                }
                """
                        .formatted(deviceId, sessionId);

        mockMvc.perform(
                        post("/internal/v1/telemetry/ingest")
                                .header("X-Request-Id", "req-tel-1")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(reading2))
                .andExpect(status().isCreated())
                .andExpect(header().string("X-Request-Id", "req-tel-1"))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.code").value("TELEMETRY_INGESTED"))
                .andExpect(jsonPath("$.data.lockerId").value(lockerId.toString()))
                .andExpect(jsonPath("$.data.stationId").value(stationId.toString()))
                .andExpect(jsonPath("$.data.recordedAt").value("2026-05-01T10:05:00Z"))
                .andExpect(jsonPath("$.data.duplicate").value(false))
                .andExpect(jsonPath("$.data.energyAnomaly").value(false));

        String reading1 =
                """
                {
                  "deviceId": "%s",
                  "lockerId": "%s",
                  "stationId": "%s",
                  "sessionId": "%s",
                  "voltageV": 220.10,
                  "currentA": 0.900,
                  "powerW": 198.09,
                  "energyWh": 100.00,
                  "readingType": "ENERGY_BASELINE",
                  "recordedAt": "2026-05-01T10:00:00Z"
                }
                """
                        .formatted(deviceId, lockerId, stationId, sessionId);

        mockMvc.perform(
                        post("/internal/v1/telemetry/ingest")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(reading1))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.readingType").value("ENERGY_BASELINE"));

        // Duplicate replay must be idempotent and return 200 with duplicate=true
        mockMvc.perform(
                        post("/internal/v1/telemetry/ingest")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(reading1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("TELEMETRY_DUPLICATE_IGNORED"))
                .andExpect(jsonPath("$.data.duplicate").value(true))
                .andExpect(jsonPath("$.data.recordedAt").value("2026-05-01T10:00:00Z"));

        // API-TEL-01 requires JWT (OWNER or OPERATOR) and sorts points ascending by recordedAt
        mockMvc.perform(get("/api/v1/telemetry/sessions/{sessionId}/power-curve", sessionId))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("ERR_UNAUTHORIZED"));

        String operatorToken = TestJwtSupport.token("operator1", "OPERATOR");
        mockMvc.perform(
                        get("/api/v1/telemetry/sessions/{sessionId}/power-curve", sessionId)
                                .header("Authorization", "Bearer " + operatorToken)
                                .header("X-Request-Id", "req-curve-1"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Request-Id", "req-curve-1"))
                .andExpect(jsonPath("$.code").value("TELEMETRY_POWER_CURVE_RETRIEVED"))
                .andExpect(jsonPath("$.data.sessionId").value(sessionId.toString()))
                .andExpect(jsonPath("$.data.totalPoints").value(2))
                .andExpect(jsonPath("$.data.points", hasSize(2)))
                .andExpect(jsonPath("$.data.points[0].recordedAt").value("2026-05-01T10:00:00Z"))
                .andExpect(jsonPath("$.data.points[0].readingType").value("ENERGY_BASELINE"))
                .andExpect(jsonPath("$.data.points[1].recordedAt").value("2026-05-01T10:05:00Z"))
                .andExpect(jsonPath("$.data.points[1].readingType").value("PERIODIC"));

        // Internal latest reading (with and without readingType filter)
        mockMvc.perform(
                        get(
                                "/internal/v1/telemetry/sessions/{sessionId}/latest-reading",
                                sessionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.readingType").value("PERIODIC"))
                .andExpect(jsonPath("$.data.energyWh").value(102.30));

        mockMvc.perform(
                        get("/internal/v1/telemetry/sessions/{sessionId}/latest-reading", sessionId)
                                .param("readingType", "ENERGY_BASELINE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.readingType").value("ENERGY_BASELINE"))
                .andExpect(jsonPath("$.data.energyWh").value(100.00));
    }

    @Test
    void ingestFlagsEnergyMeterDecreaseWithoutMutatingRawValue() throws Exception {
        UUID deviceId = UUID.randomUUID();
        UUID lockerId = UUID.randomUUID();
        UUID stationId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();

        String initial =
                """
                {
                  "deviceId": "%s",
                  "lockerId": "%s",
                  "stationId": "%s",
                  "sessionId": "%s",
                  "voltageV": 220.00,
                  "currentA": 1.000,
                  "powerW": 220.00,
                  "energyWh": 500.00,
                  "readingType": "ENERGY_BASELINE",
                  "recordedAt": "2026-05-01T11:00:00Z"
                }
                """
                        .formatted(deviceId, lockerId, stationId, sessionId);

        mockMvc.perform(
                        post("/internal/v1/telemetry/ingest")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(initial))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.energyAnomaly").value(false));

        String decreased =
                """
                {
                  "deviceId": "%s",
                  "lockerId": "%s",
                  "stationId": "%s",
                  "sessionId": "%s",
                  "voltageV": 220.00,
                  "currentA": 1.000,
                  "powerW": 220.00,
                  "energyWh": 450.25,
                  "readingType": "ENERGY_FINAL",
                  "recordedAt": "2026-05-01T11:10:00Z"
                }
                """
                        .formatted(deviceId, lockerId, stationId, sessionId);

        mockMvc.perform(
                        post("/internal/v1/telemetry/ingest")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(decreased))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.energyAnomaly").value(true))
                .andExpect(jsonPath("$.data.energyWh").value(450.25));
    }

    @Test
    void ingestRejectsRevokedDeviceAndOverflowValues() throws Exception {
        UUID revokedDeviceId = UUID.randomUUID();
        when(resolveDeviceContextPort.resolve(revokedDeviceId))
                .thenReturn(
                        new DeviceContext(
                                revokedDeviceId, "REVOKED", UUID.randomUUID(), UUID.randomUUID()));

        String revokedPayload =
                """
                {
                  "deviceId": "%s",
                  "voltageV": 220.00,
                  "currentA": 1.000,
                  "powerW": 220.00,
                  "energyWh": 10.00
                }
                """
                        .formatted(revokedDeviceId);

        mockMvc.perform(
                        post("/internal/v1/telemetry/ingest")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(revokedPayload))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ERR_DEVICE_REVOKED"));

        String overflowPayload =
                """
                {
                  "deviceId": "%s",
                  "lockerId": "%s",
                  "stationId": "%s",
                  "voltageV": 10000.00,
                  "currentA": 1.000,
                  "powerW": 220.00,
                  "energyWh": 10.00
                }
                """
                        .formatted(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());

        mockMvc.perform(
                        post("/internal/v1/telemetry/ingest")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(overflowPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ERR_VALIDATION_FAILED"));
    }

    @Test
    void powerCurveReturns404WhenEmptyAndDroppedThresholdsEndpointReturns404() throws Exception {
        String ownerToken = TestJwtSupport.token("owner1", "OWNER");

        mockMvc.perform(
                        get("/api/v1/telemetry/sessions/{sessionId}/power-curve", UUID.randomUUID())
                                .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ERR_TELEMETRY_NOT_FOUND"));

        mockMvc.perform(
                        get("/api/v1/telemetry/thresholds")
                                .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ERR_NOT_FOUND"));
    }
}
