package com.cazka.telemetry.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "cazka")
public class TelemetryProperties {

    private final Security security = new Security();
    private final TelemetryConfig telemetry = new TelemetryConfig();

    public Security getSecurity() {
        return security;
    }

    public TelemetryConfig getTelemetry() {
        return telemetry;
    }

    public static class Security {

        private final Jwt jwt = new Jwt();

        public Jwt getJwt() {
            return jwt;
        }
    }

    public static class Jwt {

        private String issuer = "cazka-auth-service";
        private String publicKey;

        public String getIssuer() {
            return issuer;
        }

        public void setIssuer(String issuer) {
            this.issuer = issuer;
        }

        public String getPublicKey() {
            return publicKey;
        }

        public void setPublicKey(String publicKey) {
            this.publicKey = publicKey;
        }
    }

    public static class TelemetryConfig {

        private String deviceRegistryBaseUrl = "http://localhost:8082";
        private int registryConnectTimeoutMs = 2000;
        private int registryReadTimeoutMs = 5000;

        public String getDeviceRegistryBaseUrl() {
            return deviceRegistryBaseUrl;
        }

        public void setDeviceRegistryBaseUrl(String deviceRegistryBaseUrl) {
            this.deviceRegistryBaseUrl = deviceRegistryBaseUrl;
        }

        public int getRegistryConnectTimeoutMs() {
            return registryConnectTimeoutMs;
        }

        public void setRegistryConnectTimeoutMs(int registryConnectTimeoutMs) {
            this.registryConnectTimeoutMs = registryConnectTimeoutMs;
        }

        public int getRegistryReadTimeoutMs() {
            return registryReadTimeoutMs;
        }

        public void setRegistryReadTimeoutMs(int registryReadTimeoutMs) {
            this.registryReadTimeoutMs = registryReadTimeoutMs;
        }
    }
}
