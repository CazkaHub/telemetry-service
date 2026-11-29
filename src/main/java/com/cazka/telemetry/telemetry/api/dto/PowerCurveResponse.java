package com.cazka.telemetry.telemetry.api.dto;

import java.util.List;
import java.util.UUID;

public class PowerCurveResponse {

    private final UUID sessionId;
    private final int totalPoints;
    private final List<PowerCurvePointResponse> points;

    public PowerCurveResponse(
            UUID sessionId, int totalPoints, List<PowerCurvePointResponse> points) {
        this.sessionId = sessionId;
        this.totalPoints = totalPoints;
        this.points = points;
    }

    public UUID getSessionId() {
        return sessionId;
    }

    public int getTotalPoints() {
        return totalPoints;
    }

    public List<PowerCurvePointResponse> getPoints() {
        return points;
    }
}
