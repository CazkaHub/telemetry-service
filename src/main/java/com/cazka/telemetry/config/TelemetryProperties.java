package com.cazka.telemetry.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@ConfigurationProperties(prefix = "cazka")
public class TelemetryProperties {

    private final Security security = new Security();
    private final TelemetryConfig telemetry = new TelemetryConfig();

    @Getter
    public static class Security {

        private final Jwt jwt = new Jwt();
    }

    @Getter
    @Setter
    public static class Jwt {

        private String issuer = "cazka-auth-service";
        private String publicKey;
    }

    @Getter
    @Setter
    public static class TelemetryConfig {

        private String deviceRegistryBaseUrl = "http://localhost:8082";
        private int registryConnectTimeoutMs = 2000;
        private int registryReadTimeoutMs = 5000;
    }
}
