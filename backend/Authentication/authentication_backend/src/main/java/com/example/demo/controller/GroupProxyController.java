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
 * Chuyen tiep {@code /api/v1/groups/**} sang Group Service (loopback :8086).
 * Giu nguyen Bearer vi Group Service tu xac thuc lai qua {@code /auth/me}.
 */
@RestController
public class GroupProxyController {

    /** Group chi nhan JSON nho (tao nhom, tin nhan). */
    private static final int BODY_LIMIT = 16 * 1024;

    private final RestClient restClient;

    public GroupProxyController(
            @Value("${app.group.base-url:http://127.0.0.1:8086}") String baseUrl,
            @Value("${app.group.proxy.connect-timeout-ms:2000}") int connectTimeoutMs,
            @Value("${app.group.proxy.read-timeout-ms:10000}") int readTimeoutMs
    ) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeoutMs);
        factory.setReadTimeout(readTimeoutMs);
        this.restClient = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    /** Tep dinh kem chat nhom: toi da 5 MB (cong them phan dau cho tham so). */
    static final int FILE_BODY_LIMIT = 5 * 1024 * 1024 + 1024;

    private static final java.util.regex.Pattern FILE_PATH =
            java.util.regex.Pattern.compile(".*/groups/\\d+/messages/files$");

    /** Gioi han body theo duong dan: chi diem gui file moi duoc nhan body lon. */
    static int bodyLimit(String method, String path) {
        return "POST".equals(method) && FILE_PATH.matcher(path).matches()
                ? FILE_BODY_LIMIT : BODY_LIMIT;
    }

    @RequestMapping("/api/v1/groups/**")
    public ResponseEntity<byte[]> forward(HttpServletRequest request) throws IOException {

        int limit = bodyLimit(request.getMethod(), request.getRequestURI());
        if (request.getContentLengthLong() > limit) {
            return error(HttpStatus.PAYLOAD_TOO_LARGE, "Dữ liệu gửi lên quá lớn.");
        }

        byte[] body = request.getInputStream().readNBytes(limit + 1);
        if (body.length > limit) {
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
                // Header bao ve cua tep tai ve phai toi duoc client, neu khong tep HTML/SVG
                // co the bi hien thi thay vi tai ve.
                for (String header : new String[]{
                        HttpHeaders.CONTENT_DISPOSITION, "X-Content-Type-Options",
                        HttpHeaders.CACHE_CONTROL}) {
                    String value = inbound.getHeaders().getFirst(header);
                    if (value != null) {
                        builder.header(header, value);
                    }
                }
                return builder.body(payload.length == 0 ? null : payload);
            });

        } catch (ResourceAccessException ex) {
            return error(HttpStatus.SERVICE_UNAVAILABLE,
                    "Dịch vụ nhóm học tạm thời không phản hồi. Vui lòng thử lại sau.");
        }
    }

    private static ResponseEntity<byte[]> error(HttpStatus status, String message) {
        byte[] body = ("{\"success\":false,\"message\":\"" + message + "\",\"data\":null}")
                .getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(body);
    }
}
