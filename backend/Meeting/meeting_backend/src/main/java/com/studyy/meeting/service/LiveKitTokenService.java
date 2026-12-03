package com.studyy.meeting.service;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Ky access token cho LiveKit. LiveKit dung JWT HS256: {@code iss} la API key,
 * {@code sub} la identity, claim {@code video} chua quyen vao phong.
 */
@Service
public class LiveKitTokenService {

    private static final Pattern ROOM = Pattern.compile("[A-Za-z0-9_-]{1,64}");

    private final String url;
    private final String apiKey;
    private final SecretKey key;
    private final long ttlSeconds;

    public LiveKitTokenService(
            @Value("${app.livekit.url}") String url,
            @Value("${app.livekit.api-key}") String apiKey,
            @Value("${app.livekit.api-secret}") String apiSecret,
            @Value("${app.livekit.token-ttl-seconds:7200}") long ttlSeconds
    ) {
        // Secret cua LiveKit la chuoi thuong (khong base64). HS256 can >= 32 byte.
        this.key = Keys.hmacShaKeyFor(apiSecret.getBytes(StandardCharsets.UTF_8));
        this.url = url;
        this.apiKey = apiKey;
        this.ttlSeconds = ttlSeconds;
    }

    public record Grant(String url, String token, String room, String identity) {
    }

    public Grant grant(Long userId, String room, String displayName) {

        if (room == null || !ROOM.matcher(room).matches()) {
            throw new IllegalArgumentException(
                    "Tên phòng chỉ gồm chữ, số, dấu gạch ngang hoặc gạch dưới (tối đa 64 ký tự)");
        }

        String identity = userId.toString();
        Instant now = Instant.now();

        var builder = Jwts.builder()
                .issuer(apiKey)
                .subject(identity)
                .notBefore(Date.from(now))
                .expiration(Date.from(now.plusSeconds(ttlSeconds)))
                .claim("video", Map.of(
                        "room", room,
                        "roomJoin", true,
                        "canPublish", true,
                        "canSubscribe", true,
                        "canPublishData", true
                ));

        if (displayName != null && !displayName.isBlank()) {
            builder.claim("name", displayName.trim());
        }

        String token = builder.signWith(key, Jwts.SIG.HS256).compact();

        return new Grant(url, token, room, identity);
    }
}
