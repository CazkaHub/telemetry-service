package com.cazka.telemetry.telemetry.domain;

import java.util.UUID;

public class DeviceContext {

    private final UUID deviceId;
    private final String deviceStatus;
    private final UUID lockerId;
    private final UUID stationId;

    public DeviceContext(UUID deviceId, String deviceStatus, UUID lockerId, UUID stationId) {
        this.deviceId = deviceId;
        this.deviceStatus = deviceStatus;
        this.lockerId = lockerId;
        this.stationId = stationId;
    }

    public UUID getDeviceId() {
        return deviceId;
    }

    public String getDeviceStatus() {
        return deviceStatus;
    }

    public UUID getLockerId() {
        return lockerId;
    }

    public UUID getStationId() {
        return stationId;
    }

    public boolean isRevoked() {
        return "REVOKED".equalsIgnoreCase(deviceStatus);
    }
}
