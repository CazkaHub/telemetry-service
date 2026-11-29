package com.cazka.telemetry.telemetry.api;

import com.cazka.telemetry.common.response.ApiResponse;
import com.cazka.telemetry.telemetry.api.dto.PowerCurveResponse;
import com.cazka.telemetry.telemetry.application.TelemetryService;
import java.time.Clock;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/telemetry")
public class PowerCurveController {

    private final TelemetryService telemetryService;
    private final Clock clock;

    public PowerCurveController(TelemetryService telemetryService, Clock clock) {
        this.telemetryService = telemetryService;
        this.clock = clock;
    }

    @GetMapping("/sessions/{sessionId}/power-curve")
    public ResponseEntity<ApiResponse<PowerCurveResponse>> getPowerCurve(
            @PathVariable UUID sessionId) {
        PowerCurveResponse data = telemetryService.getPowerCurve(sessionId);
        return ResponseEntity.ok(
                ApiResponse.ok(
                        "TELEMETRY_POWER_CURVE_RETRIEVED",
                        "Kurva daya sesi berhasil diambil",
                        data,
                        clock.instant()));
    }
}
