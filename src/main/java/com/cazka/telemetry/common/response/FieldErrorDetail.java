package com.cazka.telemetry.common.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class FieldErrorDetail {

    private final String field;
    private final String reason;
}
