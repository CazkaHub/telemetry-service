package com.cazka.telemetry.telemetry.domain;

import java.util.UUID;

public interface ResolveDeviceContextPort {

    DeviceContext resolve(UUID deviceId);
}
