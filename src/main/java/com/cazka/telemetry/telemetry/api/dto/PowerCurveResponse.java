package com.cazka.telemetry.telemetry.api.dto;

import java.util.List;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class PowerCurveResponse {

    private final UUID sessionId;
    private final int totalPoints;
    private final List<PowerCurvePointResponse> points;
}
