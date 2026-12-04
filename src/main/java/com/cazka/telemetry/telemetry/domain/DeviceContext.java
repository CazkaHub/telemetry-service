package com.cazka.telemetry.telemetry.domain;

import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class DeviceContext {

    private final UUID deviceId;
    private final String deviceStatus;
    private final UUID lockerId;
    private final UUID stationId;

    public boolean isRevoked() {
        return "REVOKED".equalsIgnoreCase(deviceStatus);
    }
}
