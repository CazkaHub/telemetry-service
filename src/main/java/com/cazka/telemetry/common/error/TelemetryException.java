package com.cazka.telemetry.common.error;

import org.springframework.http.HttpStatus;

public class TelemetryException extends RuntimeException {

    private final String errorCode;
    private final HttpStatus httpStatus;

    public TelemetryException(String errorCode, String message, HttpStatus httpStatus) {
        super(message);
        this.errorCode = errorCode;
        this.httpStatus = httpStatus;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }
}
