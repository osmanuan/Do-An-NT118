package com.studyy.test.security;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;

import java.time.Instant;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtServiceTest {

    private static final String TEST_SECRET_BASE64 =
            "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";

    private final SecretKey signingKey =
            Keys.hmacShaKeyFor(
                    Decoders.BASE64.decode(TEST_SECRET_BASE64)
            );

    private final JwtService jwtService =
            new JwtService(TEST_SECRET_BASE64);

    @Test
    void extractUserId_whenValidAccessToken_returnsUserId() {

        String token = createToken(
                "42",
                "access",
                "100",
                Instant.now().plusSeconds(60)
        );

        assertEquals(
                42L,
                jwtService.extractUserId(token)
        );
    }

    @Test
    void extractUserId_whenTokenIsNotAccessToken_throwsException() {

        String token = createToken(
                "42",
                "refresh",
                "100",
                Instant.now().plusSeconds(60)
        );

        assertThrows(
                JwtException.class,
                () -> jwtService.extractUserId(token)
        );
    }

    @Test
    void extractUserId_whenSessionIdMissing_throwsException() {

        String token = createToken(
                "42",
                "access",
                null,
                Instant.now().plusSeconds(60)
        );

        assertThrows(
                JwtException.class,
                () -> jwtService.extractUserId(token)
        );
    }

    @Test
    void extractUserId_whenSubjectIsNotNumeric_throwsException() {

        String token = createToken(
                "invalid-user-id",
                "access",
                "100",
                Instant.now().plusSeconds(60)
        );

        assertThrows(
                JwtException.class,
                () -> jwtService.extractUserId(token)
        );
    }

    @Test
    void extractUserId_whenTokenExpired_throwsException() {

        String token = createToken(
                "42",
                "access",
                "100",
                Instant.now().minusSeconds(1)
        );

        assertThrows(
                JwtException.class,
                () -> jwtService.extractUserId(token)
        );
    }

    @Test
    void constructor_whenSecretTooShort_throwsException() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new JwtService("YWJj")
        );
    }

    private String createToken(
            String subject,
            String type,
            String sessionId,
            Instant expiration
    ) {

        Instant issuedAt = Instant.now().minusSeconds(120);

        var builder = Jwts.builder()
                .subject(subject)
                .claim("type", type)
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(expiration));

        if (sessionId != null) {
            builder.claim("sid", sessionId);
        }

        return builder
                .signWith(signingKey)
                .compact();
    }
}
