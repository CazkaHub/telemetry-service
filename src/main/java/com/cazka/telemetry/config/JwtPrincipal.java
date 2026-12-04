package com.cazka.telemetry.config;

import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class JwtPrincipal {

    private final UUID userId;
    private final String username;
    private final String role;
}
