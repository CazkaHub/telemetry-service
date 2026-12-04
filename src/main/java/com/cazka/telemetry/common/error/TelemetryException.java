package com.cazka.telemetry.common.error;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class TelemetryException extends RuntimeException {

    private final String errorCode;
    private final HttpStatus httpStatus;

    public TelemetryException(String errorCode, String message, HttpStatus httpStatus) {
        super(message);
        this.errorCode = errorCode;
        this.httpStatus = httpStatus;
    }
}
