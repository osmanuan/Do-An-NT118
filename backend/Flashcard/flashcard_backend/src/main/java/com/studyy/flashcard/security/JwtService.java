package com.studyy.flashcard.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;

@Service
public class JwtService {

    private final SecretKey secretKey;

    public JwtService(
            @Value("${app.jwt.secret-base64}") String secretBase64
    ) {

        byte[] keyBytes =
                Decoders.BASE64.decode(secretBase64);

        this.secretKey =
                Keys.hmacShaKeyFor(keyBytes);
    }

    public Long extractUserId(String token) {

        Claims claims = parseClaims(token);

        String type =
                claims.get(
                        "type",
                        String.class
                );

        if (!"access".equals(type)) {
            throw new IllegalArgumentException(
                    "Token không phải Access Token"
            );
        }

        String subject = claims.getSubject();

        if (subject == null) {
            throw new IllegalArgumentException(
                    "Token không có userId"
            );
        }

        try {
            return Long.valueOf(subject);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(
                    "userId trong token không hợp lệ"
            );
        }
    }

    private Claims parseClaims(String token) {

        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}