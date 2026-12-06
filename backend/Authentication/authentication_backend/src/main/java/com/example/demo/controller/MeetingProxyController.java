package com.example.demo.controller;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;

/**
 * Chuyen tiep {@code /api/v1/meetings/**} sang Meeting Service (loopback :8085).
 * Giu nguyen Bearer vi Meeting Service tu xac thuc lai qua {@code /auth/me}.
 */
@RestController
public class MeetingProxyController {

    /** Meeting chi nhan JSON nho (xin token phong). */
    private static final int BODY_LIMIT = 16 * 1024;

    private final RestClient restClient;

    public MeetingProxyController(
            @Value("${app.meeting.base-url:http://127.0.0.1:8085}") String baseUrl,
            @Value("${app.meeting.proxy.connect-timeout-ms:2000}") int connectTimeoutMs,
            @Value("${app.meeting.proxy.read-timeout-ms:10000}") int readTimeoutMs
    ) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeoutMs);
        factory.setReadTimeout(readTimeoutMs);
        this.restClient = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    @RequestMapping("/api/v1/meetings/**")
    public ResponseEntity<byte[]> forward(HttpServletRequest request) throws IOException {

        if (request.getContentLengthLong() > BODY_LIMIT) {
            return error(HttpStatus.PAYLOAD_TOO_LARGE, "Dữ liệu gửi lên quá lớn.");
        }

        byte[] body = request.getInputStream().readNBytes(BODY_LIMIT + 1);
        if (body.length > BODY_LIMIT) {
            return error(HttpStatus.PAYLOAD_TOO_LARGE, "Dữ liệu gửi lên quá lớn.");
        }

        if (ProxyBodies.truncated(request, body)) {
            return ProxyBodies.incomplete();
        }

        String query = request.getQueryString();
        String path = request.getRequestURI();
        URI target = URI.create(query == null || query.isEmpty() ? path : path + "?" + query);

        try {
            RestClient.RequestBodySpec spec = restClient
                    .method(HttpMethod.valueOf(request.getMethod()))
                    .uri(target)
                    .headers(headers -> {
                        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
                        if (authorization != null && !authorization.isBlank()) {
                            headers.set(HttpHeaders.AUTHORIZATION, authorization);
                        }
                        String contentType = request.getContentType();
                        if (contentType != null && !contentType.isBlank()) {
                            headers.set(HttpHeaders.CONTENT_TYPE, contentType);
                        }
                        headers.set(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE);
                    });

            RestClient.RequestHeadersSpec<?> ready = body.length == 0 ? spec : spec.body(body);

            return ready.exchange((outbound, inbound) -> {
                byte[] payload = inbound.getBody() == null
                        ? new byte[0]
                        : inbound.getBody().readAllBytes();
                ResponseEntity.BodyBuilder builder = ResponseEntity.status(inbound.getStatusCode());
                MediaType type = inbound.getHeaders().getContentType();
                if (type != null) {
                    builder.contentType(type);
                }
                return builder.body(payload.length == 0 ? null : payload);
            });

        } catch (ResourceAccessException ex) {
            return error(HttpStatus.SERVICE_UNAVAILABLE,
                    "Dịch vụ phòng họp tạm thời không phản hồi. Vui lòng thử lại sau.");
        }
    }

    private static ResponseEntity<byte[]> error(HttpStatus status, String message) {
        byte[] body = ("{\"success\":false,\"message\":\"" + message + "\",\"data\":null}")
                .getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(body);
    }
}
