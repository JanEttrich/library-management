package io.github.janettrich.librarymanagement.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtValidationException;
import org.springframework.security.oauth2.jwt.JwsHeader;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtRoundTripTest {

    private static final String ISSUER = "library-management";
    private static final String SUBJECT = "MEM-000001";

    private JwtEncoder encoder;
    private JwtDecoder decoder;

    @BeforeEach
    void setUp() {
        SecurityConfig config = securityConfig(randomSecret(32), ISSUER);
        var key = config.jwtSecretKey();
        encoder = config.jwtEncoder(key);
        decoder = config.jwtDecoder(key);
    }

    @Test
    void decodeReturnsClaimsOfTokenItEncoded() {
        Instant now = Instant.now();
        String token = encode(encoder, claims(ISSUER, now, now.plus(Duration.ofHours(1))));

        Jwt jwt = decoder.decode(token);

        assertEquals(SUBJECT, jwt.getSubject());
        // getIssuer() converts the claim to a URL and fails for a plain string issuer
        assertEquals(ISSUER, jwt.getClaimAsString("iss"));
        assertEquals(List.of("MEMBER"), jwt.getClaimAsStringList("roles"));
        assertEquals("HS256", jwt.getHeaders().get("alg").toString());
    }

    @Test
    void decodeRejectsTokenSignedWithDifferentKey() {
        SecurityConfig otherConfig = securityConfig(randomSecret(32), ISSUER);
        JwtEncoder otherEncoder = otherConfig.jwtEncoder(otherConfig.jwtSecretKey());
        Instant now = Instant.now();
        String token = encode(otherEncoder, claims(ISSUER, now, now.plus(Duration.ofHours(1))));

        BadJwtException exception = assertThrows(BadJwtException.class, () -> decoder.decode(token));
        assertTrue(exception.getMessage().contains("Invalid signature"), exception.getMessage());
    }

    @Test
    void decodeRejectsTokenWithTamperedPayload() {
        Instant now = Instant.now();
        String token = encode(encoder, claims(ISSUER, now, now.plus(Duration.ofHours(1))));

        // Swap the subject in the payload but keep the original header and signature
        String[] parts = token.split("\\.");
        String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
        String tamperedPayload = payload.replace(SUBJECT, "MEM-999999");
        String tamperedToken = parts[0] + "."
                + Base64.getUrlEncoder().withoutPadding().encodeToString(tamperedPayload.getBytes(StandardCharsets.UTF_8))
                + "." + parts[2];

        assertNotEquals(payload, tamperedPayload);
        BadJwtException exception = assertThrows(BadJwtException.class, () -> decoder.decode(tamperedToken));
        assertTrue(exception.getMessage().contains("Invalid signature"), exception.getMessage());
    }

    @Test
    void decodeRejectsExpiredToken() {
        // Well beyond the default clock skew of 60 seconds
        Instant now = Instant.now();
        String token = encode(encoder, claims(ISSUER, now.minus(Duration.ofHours(2)), now.minus(Duration.ofHours(1))));

        JwtValidationException exception = assertThrows(JwtValidationException.class, () -> decoder.decode(token));
        assertTrue(exception.getMessage().contains("expired"), exception.getMessage());
    }

    @Test
    void decodeRejectsTokenFromDifferentIssuer() {
        Instant now = Instant.now();
        String token = encode(encoder, claims("someone-else", now, now.plus(Duration.ofHours(1))));

        JwtValidationException exception = assertThrows(JwtValidationException.class, () -> decoder.decode(token));
        assertTrue(exception.getMessage().contains("iss"), exception.getMessage());
    }

    @Test
    void jwtSecretKeyRejectsKeyShorterThan32Bytes() {
        SecurityConfig config = securityConfig(randomSecret(16), ISSUER);

        assertThrows(IllegalStateException.class, config::jwtSecretKey);
    }

    @Test
    void jwtSecretKeyRejectsInvalidBase64() {
        SecurityConfig config = securityConfig("not-base64!", ISSUER);

        assertThrows(IllegalArgumentException.class, config::jwtSecretKey);
    }

    private static SecurityConfig securityConfig(String secret, String issuer) {
        return new SecurityConfig(new JwtProperties(secret, Duration.ofHours(1), issuer));
    }

    private static String randomSecret(int bytes) {
        byte[] key = new byte[bytes];
        new SecureRandom().nextBytes(key);
        return Base64.getEncoder().encodeToString(key);
    }

    private static JwtClaimsSet claims(String issuer, Instant issuedAt, Instant expiresAt) {
        return JwtClaimsSet.builder()
                .issuer(issuer)
                .subject(SUBJECT)
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .claim("roles", List.of("MEMBER"))
                .build();
    }

    private static String encode(JwtEncoder encoder, JwtClaimsSet claims) {
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
