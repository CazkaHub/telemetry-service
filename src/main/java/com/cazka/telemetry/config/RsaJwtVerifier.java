package com.cazka.telemetry.config;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.security.interfaces.RSAPublicKey;
import java.text.ParseException;
import java.time.Clock;
import java.util.Date;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RsaJwtVerifier {

    private final RSAPublicKey publicKey;
    private final TelemetryProperties properties;
    private final Clock clock;

    public VerificationResult verify(String token) {
        if (token == null || token.isBlank()) {
            return VerificationResult.unauthorized();
        }
        try {
            SignedJWT signedJwt = SignedJWT.parse(token);
            if (!JWSAlgorithm.RS256.equals(signedJwt.getHeader().getAlgorithm())) {
                return VerificationResult.unauthorized();
            }
            if (!signedJwt.verify(new RSASSAVerifier(publicKey))) {
                return VerificationResult.unauthorized();
            }
            JWTClaimsSet claims = signedJwt.getJWTClaimsSet();
            String issuer = properties.getSecurity().getJwt().getIssuer();
            if (issuer != null && !issuer.isBlank() && !issuer.equals(claims.getIssuer())) {
                return VerificationResult.unauthorized();
            }
            Date exp = claims.getExpirationTime();
            if (exp == null || !exp.toInstant().isAfter(clock.instant())) {
                return VerificationResult.expired();
            }
            UUID userId = UUID.fromString(claims.getSubject());
            String username = claims.getStringClaim("username");
            String role = claims.getStringClaim("role");
            if (username == null
                    || username.isBlank()
                    || (!"OWNER".equals(role) && !"OPERATOR".equals(role))) {
                return VerificationResult.unauthorized();
            }
            return VerificationResult.valid(new JwtPrincipal(userId, username, role));
        } catch (ParseException | JOSEException | IllegalArgumentException ex) {
            return VerificationResult.unauthorized();
        }
    }

    @Getter
    @AllArgsConstructor(access = AccessLevel.PRIVATE)
    public static class VerificationResult {

        private final JwtPrincipal principal;
        private final String errorCode;

        public static VerificationResult valid(JwtPrincipal principal) {
            return new VerificationResult(principal, null);
        }

        public static VerificationResult expired() {
            return new VerificationResult(null, "ERR_TOKEN_EXPIRED");
        }

        public static VerificationResult unauthorized() {
            return new VerificationResult(null, "ERR_UNAUTHORIZED");
        }

        public boolean isValid() {
            return principal != null;
        }
    }
}
