package com.cazka.telemetry.config;

import java.security.KeyFactory;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class TelemetryConfig {

    @Bean
    public Clock systemClock() {
        return Clock.systemUTC();
    }

    @Bean
    public RestClient deviceRegistryRestClient(
            ObjectProvider<RestClient.Builder> restClientBuilderProvider,
            TelemetryProperties properties) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(
                Duration.ofMillis(properties.getTelemetry().getRegistryConnectTimeoutMs()));
        factory.setReadTimeout(
                Duration.ofMillis(properties.getTelemetry().getRegistryReadTimeoutMs()));
        return restClientBuilderProvider
                .getIfAvailable(RestClient::builder)
                .baseUrl(properties.getTelemetry().getDeviceRegistryBaseUrl())
                .requestFactory(factory)
                .build();
    }

    @Bean
    public RSAPublicKey jwtPublicKey(TelemetryProperties properties) {
        String pem = properties.getSecurity().getJwt().getPublicKey();
        if (pem == null || pem.isBlank()) {
            throw new IllegalStateException(
                    "Required JWT public key (cazka.security.jwt.public-key) is missing");
        }
        try {
            String normalized =
                    pem.replace("\\n", "\n")
                            .replace("-----BEGIN PUBLIC KEY-----", "")
                            .replace("-----END PUBLIC KEY-----", "")
                            .replaceAll("\\s+", "");
            byte[] decoded = Base64.getDecoder().decode(normalized);
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            return (RSAPublicKey) keyFactory.generatePublic(new X509EncodedKeySpec(decoded));
        } catch (Exception ex) {
            throw new IllegalStateException(
                    "Invalid RSA X.509 public key configuration for RS256 verification", ex);
        }
    }
}
