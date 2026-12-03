
package com.studyy.test.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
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
            @Value("${app.jwt.secret-base64}")
            String secretBase64
    ) {
        if (secretBase64 == null || secretBase64.isBlank()) {
            throw new IllegalArgumentException(
                    "JWT_SECRET_BASE64 chưa được cấu hình"
            );
        }

        // Giải mã Base64 thành byte[] giống Auth và Study.
        byte[] keyBytes = Decoders.BASE64.decode(
                secretBase64.trim()
        );

        // HMAC-SHA256 yêu cầu khóa tối thiểu 256 bit (32 byte).
        if (keyBytes.length < 32) {
            throw new IllegalArgumentException(
                    "JWT secret phải có ít nhất 32 byte sau khi giải mã Base64"
            );
        }

        this.secretKey = Keys.hmacShaKeyFor(keyBytes);
    }

    public Long extractUserId(String token) {

        Claims claims = parseClaims(token);

        // Chỉ chấp nhận Access Token.
        String tokenType = claims.get(
                "type",
                String.class
        );

        if (!"access".equals(tokenType)) {
            throw new JwtException(
                    "Token không phải Access Token"
            );
        }

        // Auth tạo Access Token với claim sid.
        // Kiểm tra claim này để đồng bộ với Auth.
        String sessionId = claims.get(
                "sid",
                String.class
        );

        if (sessionId == null || sessionId.isBlank()) {
            throw new JwtException(
                    "Token không chứa session id"
            );
        }

        // Subject của Auth chính là userId.
        String subject = claims.getSubject();

        if (subject == null || subject.isBlank()) {
            throw new JwtException(
                    "Token không chứa user id"
            );
        }

        try {
            long userId = Long.parseLong(subject);

            if (userId <= 0) {
                throw new NumberFormatException();
            }

            return userId;

        } catch (NumberFormatException exception) {

            throw new JwtException(
                    "User id trong token không hợp lệ",
                    exception
            );
        }
    }

    private Claims parseClaims(String token) {

        if (token == null || token.isBlank()) {
            throw new JwtException("JWT không được để trống");
        }

        return Jwts
                .parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
