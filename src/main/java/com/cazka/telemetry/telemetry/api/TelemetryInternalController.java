package com.cazka.telemetry.telemetry.api;

import com.cazka.telemetry.common.response.ApiResponse;
import com.cazka.telemetry.telemetry.api.dto.IngestTelemetryRequest;
import com.cazka.telemetry.telemetry.api.dto.IngestTelemetryResponse;
import com.cazka.telemetry.telemetry.application.TelemetryService;
import com.cazka.telemetry.telemetry.domain.ReadingType;
import jakarta.validation.Valid;
import java.time.Clock;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/v1/telemetry")
public class TelemetryInternalController {

    private final TelemetryService telemetryService;
    private final Clock clock;

    public TelemetryInternalController(TelemetryService telemetryService, Clock clock) {
        this.telemetryService = telemetryService;
        this.clock = clock;
    }

    @PostMapping("/ingest")
    public ResponseEntity<ApiResponse<IngestTelemetryResponse>> ingest(
            @Valid @RequestBody IngestTelemetryRequest request) {
        IngestTelemetryResponse data = telemetryService.ingest(request);
        HttpStatus status = data.isDuplicate() ? HttpStatus.OK : HttpStatus.CREATED;
        String code = data.isDuplicate() ? "TELEMETRY_DUPLICATE_IGNORED" : "TELEMETRY_INGESTED";
        String message =
                data.isDuplicate()
                        ? "Data telemetri duplikat diabaikan secara idempoten"
                        : "Data telemetri berhasil disimpan";
        return ResponseEntity.status(status)
                .body(ApiResponse.ok(code, message, data, clock.instant()));
    }

    @GetMapping("/sessions/{sessionId}/latest-reading")
    public ResponseEntity<ApiResponse<IngestTelemetryResponse>> getLatestReading(
            @PathVariable UUID sessionId,
            @RequestParam(name = "readingType", required = false) ReadingType readingType) {
        IngestTelemetryResponse data = telemetryService.getLatestReading(sessionId, readingType);
        return ResponseEntity.ok(
                ApiResponse.ok(
                        "TELEMETRY_LATEST_RETRIEVED",
                        "Pembacaan telemetri terbaru berhasil diambil",
                        data,
                        clock.instant()));
    }
}
