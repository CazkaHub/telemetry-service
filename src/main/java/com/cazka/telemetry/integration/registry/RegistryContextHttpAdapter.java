package com.cazka.telemetry.integration.registry;

import com.cazka.telemetry.common.error.TelemetryException;
import com.cazka.telemetry.telemetry.domain.DeviceContext;
import com.cazka.telemetry.telemetry.domain.ResolveDeviceContextPort;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

@Component
@RequiredArgsConstructor
public class RegistryContextHttpAdapter implements ResolveDeviceContextPort {

    private final RestClient deviceRegistryRestClient;

    @Override
    public DeviceContext resolve(UUID deviceId) {
        try {
            RestClient.RequestHeadersSpec<?> req =
                    deviceRegistryRestClient
                            .get()
                            .uri("/internal/v1/devices/{deviceId}/context", deviceId);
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
            return DeviceContext.builder()
                    .deviceId(dto.getDeviceId())
                    .deviceStatus(dto.getDeviceStatus())
                    .lockerId(dto.getLockerId())
                    .stationId(dto.getStationId())
                    .build();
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

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RegistryDeviceContextDto {

        private UUID deviceId;
        private String deviceStatus;
        private UUID lockerId;
        private UUID stationId;
    }
}
