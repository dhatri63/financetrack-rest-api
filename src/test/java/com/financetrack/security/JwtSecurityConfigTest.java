package com.financetrack.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JwtSecurityConfigTest {
    private final JwtSecurityConfig config = new JwtSecurityConfig();

    private String validBase64Secret() {
        byte[] key = new byte[32];
        for (int i = 0; i < key.length; i++) key[i] = (byte) (i + 1);
        return Base64.getEncoder().encodeToString(key);
    }

    @Test
    void validSecretCreatesHmacKey() {
        SecretKey key = config.jwtSecretKey(validBase64Secret());
        assertEquals("HmacSHA256", key.getAlgorithm());
        assertEquals(32, key.getEncoded().length);
    }

    @Test
    void missingSecretIsRejected() {
        var error = assertThrows(IllegalStateException.class,
                () -> config.jwtSecretKey(""));
        assertTrue(error.getMessage().contains("FINANCETRACK_JWT_SECRET"));
    }

    @Test
    void malformedBase64SecretIsRejected() {
        var error = assertThrows(IllegalStateException.class,
                () -> config.jwtSecretKey("this is not base64!!!"));
        assertTrue(error.getMessage().contains("Base64"));
    }

    @Test
    void shortSecretIsRejected() {
        var error = assertThrows(IllegalStateException.class,
                () -> config.jwtSecretKey(Base64.getEncoder().encodeToString(new byte[16])));
        assertTrue(error.getMessage().contains("32"));
    }

    @Test
    void passwordEncoderHashesAndMatchesPassword() {
        var passwords = config.passwordEncoder();
        String hash = passwords.encode("test-strong-password-123");
        assertNotEquals("test-strong-password-123", hash);
        assertTrue(passwords.matches("test-strong-password-123", hash));
        assertFalse(passwords.matches("wrong-password", hash));
    }

    @Test
    void encodedTokenCanBeDecodedWhenIssuerIsValid() {
        SecretKey key = config.jwtSecretKey(validBase64Secret());
        var encoder = config.jwtEncoder(key);
        var decoder = config.jwtDecoder(key);
        Instant now = Instant.now();
        var claims = JwtClaimsSet.builder()
                .issuer("financetrack")
                .subject("admin@financetrack.local")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(1800))
                .claim("roles", List.of("ADMIN"))
                .build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();

        var decoded = decoder.decode(token);
        assertEquals("admin@financetrack.local", decoded.getSubject());
        assertEquals("financetrack", decoded.getClaimAsString("iss"));
        assertEquals(List.of("ADMIN"), decoded.getClaimAsStringList("roles"));
    }

    @Test
    void tokenWithWrongIssuerIsRejected() {
        SecretKey key = config.jwtSecretKey(validBase64Secret());
        var encoder = config.jwtEncoder(key);
        var decoder = config.jwtDecoder(key);
        Instant now = Instant.now();
        var claims = JwtClaimsSet.builder()
                .issuer("different-issuer")
                .subject("someone@example.com")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(1800))
                .build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();

        assertThrows(Exception.class, () -> decoder.decode(token));
    }
}
