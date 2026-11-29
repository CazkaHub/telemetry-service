package com.cazka.telemetry.integration.registry;

import com.cazka.telemetry.common.error.TelemetryException;
import com.cazka.telemetry.config.TelemetryProperties;
import com.cazka.telemetry.telemetry.domain.DeviceContext;
import com.cazka.telemetry.telemetry.domain.ResolveDeviceContextPort;
import java.time.Duration;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

@Component
public class RegistryContextHttpAdapter implements ResolveDeviceContextPort {

    private final RestClient restClient;

    public RegistryContextHttpAdapter(TelemetryProperties properties) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(
                Duration.ofMillis(properties.getTelemetry().getRegistryConnectTimeoutMs()));
        factory.setReadTimeout(
                Duration.ofMillis(properties.getTelemetry().getRegistryReadTimeoutMs()));
        this.restClient =
                RestClient.builder()
                        .baseUrl(properties.getTelemetry().getDeviceRegistryBaseUrl())
                        .requestFactory(factory)
                        .build();
    }

    @Override
    public DeviceContext resolve(UUID deviceId) {
        try {
            RestClient.RequestHeadersSpec<?> req =
                    restClient.get().uri("/internal/v1/devices/{deviceId}/context", deviceId);
            String requestId = MDC.get("requestId");
            if (requestId != null && !requestId.isBlank()) {
                req = req.header("X-Request-Id", requestId);
            }
            RegistryDeviceContextDto dto = req.retrieve().body(RegistryDeviceContextDto.class);
            if (dto == null || dto.getLockerId() == null || dto.getStationId() == null) {
                throw new TelemetryException(
                        "ERR_UNKNOWN_DEVICE",
                        "Konteks perangkat tidak ditemukan di Device Registry",
                        HttpStatus.NOT_FOUND);
            }
            return new DeviceContext(
                    dto.getDeviceId(),
                    dto.getDeviceStatus(),
                    dto.getLockerId(),
                    dto.getStationId());
        } catch (HttpClientErrorException.NotFound ex) {
            throw new TelemetryException(
                    "ERR_UNKNOWN_DEVICE",
                    "Perangkat tidak dikenal pada Device Registry",
                    HttpStatus.NOT_FOUND);
        } catch (TelemetryException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new TelemetryException(
                    "ERR_REGISTRY_UNAVAILABLE",
                    "Gagal menghubungi Device Registry Service",
                    HttpStatus.BAD_GATEWAY);
        }
    }

    public static class RegistryDeviceContextDto {

        private UUID deviceId;
        private String deviceStatus;
        private UUID lockerId;
        private UUID stationId;

        public RegistryDeviceContextDto() {}

        public UUID getDeviceId() {
            return deviceId;
        }

        public void setDeviceId(UUID deviceId) {
            this.deviceId = deviceId;
        }

        public String getDeviceStatus() {
            return deviceStatus;
        }

        public void setDeviceStatus(String deviceStatus) {
            this.deviceStatus = deviceStatus;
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
    }
}
