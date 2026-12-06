package com.example.demo.controller;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Autowired;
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
import java.io.InputStream;
import java.net.URI;

/**
 * Chuyen tiep {@code /api/v1/study-sessions/**} sang Study Service.
 *
 * <h3>Vi sao can proxy</h3>
 * <p>Study Service chi nghe {@code 127.0.0.1:8082} — khong mo ra internet, va
 * khong co hostname rieng tren Cloudflare. App Android lai chi biet mot dia chi
 * duy nhat ({@code https://studxy-api.finnvnoi.top/api/v1/}). Neu khong co
 * proxy, muon goi study tu app thi phai mo them mot hostname + tunnel nua, tuc
 * la gap doi be mat tan cong va gap doi cau hinh chung chi.
 *
 * <h3>Vi sao giu nguyen Bearer</h3>
 * <p>Study Service tu xac thuc token bang cach goi nguoc lai
 * {@code GET /api/v1/auth/me} cua chinh service nay. Neu proxy thay hoac bo
 * header {@code Authorization}, moi request study se tra 401.
 *
 * <h3>Vi sao chuyen tiep tho (byte[])</h3>
 * <p>Envelope {@code {success, message, data}} cua study giong auth nhung
 * khong can parse o day: parse roi dung lai chi lam mat truong moi them sau
 * nay va bien mot response hop le thanh 500 khi schema doi. Proxy chi can
 * dung method, path, header, body va status.
 */
@RestController
public class StudyProxyController {

    /** Cac prefix ma proxy nhan. Moi thu khac de controller khac xu ly. */
    private static final String[] PREFIXES = {
            "/api/v1/study-sessions",
            "/api/v1/study-goals",
            "/api/v1/schedule-events",
            "/api/v1/flashcards"
    };

    private final RestClient restClient;
    private final RestClient flashcardClient;

    /** Test: flashcard di cung dich voi study. */
    StudyProxyController(String studyBaseUrl, int connectTimeoutMs, int readTimeoutMs) {
        this(studyBaseUrl, studyBaseUrl, connectTimeoutMs, readTimeoutMs);
    }

    @Autowired
    public StudyProxyController(
            @Value("${app.study.base-url:http://127.0.0.1:8082}") String studyBaseUrl,
            @Value("${app.flashcard.base-url:http://127.0.0.1:8084}") String flashcardBaseUrl,
            @Value("${app.study.proxy.connect-timeout-ms:2000}") int connectTimeoutMs,
            @Value("${app.study.proxy.read-timeout-ms:15000}") int readTimeoutMs
    ) {

        SimpleClientHttpRequestFactory factory =
                new SimpleClientHttpRequestFactory();

        factory.setConnectTimeout(connectTimeoutMs);
        // Doc timeout rong hon StudySessionClient (dung cho logout): proxy phai
        // cho study service goi nguoc sang auth (/auth/me, 2s connect + 3s read)
        // roi moi tinh gio va tra loi. Dat 3s se cat ngang request hop le.
        factory.setReadTimeout(readTimeoutMs);

        this.restClient = RestClient.builder()
                .baseUrl(studyBaseUrl)
                .requestFactory(factory)
                .build();

        this.flashcardClient = RestClient.builder()
                .baseUrl(flashcardBaseUrl)
                .requestFactory(factory)
                .build();
    }

    /** Flashcard la service rieng (:8084); phan con lai van o Study (:8082). */
    private RestClient clientFor(String path) {
        return path != null && path.contains("/api/v1/flashcards")
                ? flashcardClient
                : restClient;
    }

    /**
     * Chuyen tiep moi method cua study API.
     *
     * <p>Khong khai bao tung endpoint: study service da co hop dong rieng
     * ({@code docs/API-STUDY.md}) va them endpoint moi o do khong nen doi hoi
     * sua ca auth service.
     */
    @RequestMapping({
            "/api/v1/study-sessions/**",
            "/api/v1/study-goals/**",
            "/api/v1/schedule-events/**",
            "/api/v1/flashcards/**"
    })
    public ResponseEntity<byte[]> forward(HttpServletRequest request) throws IOException {

        int limit = bodyLimit(request);

        // Chan truoc khi doc: neu khong, mot request lon se bi gom het vao heap
        // cua auth service roi moi toi kiem tra kich thuoc o Study Service.
        if (request.getContentLengthLong() > limit) {
            return payloadTooLarge();
        }

        byte[] body = request.getInputStream().readNBytes(limit + 1);

        if (body.length > limit) {
            return payloadTooLarge();
        }

        if (ProxyBodies.truncated(request, body)) {
            return ProxyBodies.incomplete();
        }

        HttpMethod method = HttpMethod.valueOf(request.getMethod());

        URI target = buildTargetUri(request);

        try {
            RestClient.RequestBodySpec spec = clientFor(request.getRequestURI())
                    .method(method)
                    .uri(target)
                    .headers(headers -> {

                        // Study Service can token goc de xac thuc lai.
                        String authorization =
                                request.getHeader(HttpHeaders.AUTHORIZATION);

                        if (authorization != null && !authorization.isBlank()) {
                            headers.set(HttpHeaders.AUTHORIZATION, authorization);
                        }

                        String contentType = request.getContentType();

                        if (contentType != null && !contentType.isBlank()) {
                            headers.set(HttpHeaders.CONTENT_TYPE, contentType);
                        }

                        // Giu Accept cua client (vd. text/calendar khi xuat .ics);
                        // khong co thi mac dinh JSON nhu truoc.
                        String accept = request.getHeader(HttpHeaders.ACCEPT);

                        headers.set(
                                HttpHeaders.ACCEPT,
                                accept == null || accept.isBlank()
                                        ? MediaType.APPLICATION_JSON_VALUE
                                        : accept
                        );
                    });

            // RestClient nem NullPointerException neu goi body(null), nen GET
            // va DELETE khong body phai di qua nhanh khac.
            RestClient.RequestHeadersSpec<?> ready =
                    body == null || body.length == 0
                            ? spec
                            : spec.body(body);

            return ready.exchange((outbound, inbound) -> {

                byte[] payload = readAll(inbound.getBody());

                MediaType responseType =
                        inbound.getHeaders().getContentType();

                ResponseEntity.BodyBuilder builder = ResponseEntity
                        .status(inbound.getStatusCode());

                if (responseType != null) {
                    builder.contentType(responseType);
                }

                // 204 va body rong: tra null de Spring khong co gang
                // ghi body vao response khong co noi dung.
                return builder.body(
                        payload.length == 0 ? null : payload
                );
            });

        } catch (ResourceAccessException ex) {
            // Study service chet / qua tai: tra 503 co envelope de app hien
            // thong bao dung thay vi "khong ket noi duoc may chu" (gay hieu
            // nham la mat mang dien thoai).
            return serviceUnavailable();
        }
    }

    private static URI buildTargetUri(HttpServletRequest request) {

        String path = request.getRequestURI();

        // Binh thuong path da bat dau bang PREFIX, nhung khi ung dung duoc
        // trien khai duoi context-path thi requestURI da bao gom no. Cat ve
        // dung duong dan ma Study Service biet.
        int index = -1;

        for (String prefix : PREFIXES) {
            int found = path.indexOf(prefix);
            if (found >= 0 && (index < 0 || found < index)) {
                index = found;
            }
        }

        if (index > 0) {
            path = path.substring(index);
        }

        String query = request.getQueryString();

        return URI.create(query == null || query.isEmpty()
                ? path
                : path + "?" + query);
    }

    /** Nhap tep flashcard toi da 5 MB (cong du phong); moi route con lai chi nhan JSON nho. */
    static final int IMPORT_BODY_LIMIT = 5 * 1024 * 1024 + 1024;
    /** Anh mat the toi da 1 MB (study service kiem tra lai); chi route anh duoc nhan body lon. */
    static final int IMAGE_BODY_LIMIT = 1024 * 1024 + 1024;
    static final int DEFAULT_BODY_LIMIT = 256 * 1024;

    private static final java.util.regex.Pattern IMAGE_PATH =
            java.util.regex.Pattern.compile(".*/flashcards/cards/\\d+/images/(front|back)$");

    private static int bodyLimit(HttpServletRequest request) {
        String path = request.getRequestURI();
        if (path == null) {
            return DEFAULT_BODY_LIMIT;
        }
        if (path.endsWith("/flashcards/sets/import")) {
            return IMPORT_BODY_LIMIT;
        }
        if (IMAGE_PATH.matcher(path).matches()) {
            return IMAGE_BODY_LIMIT;
        }
        return DEFAULT_BODY_LIMIT;
    }

    private static ResponseEntity<byte[]> payloadTooLarge() {

        byte[] body = ("{\"success\":false,"
                + "\"message\":\"Dữ liệu gửi lên quá lớn.\","
                + "\"data\":null}")
                .getBytes(java.nio.charset.StandardCharsets.UTF_8);

        return ResponseEntity
                .status(HttpStatus.PAYLOAD_TOO_LARGE)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body);
    }

    private static byte[] readAll(InputStream stream) {

        if (stream == null) {
            return new byte[0];
        }

        try {
            return stream.readAllBytes();
        } catch (IOException ex) {
            throw new IllegalStateException(
                    "Không đọc được phản hồi từ Study Service",
                    ex
            );
        }
    }

    private static ResponseEntity<byte[]> serviceUnavailable() {

        byte[] body = ("{\"success\":false,"
                + "\"message\":\"Dịch vụ học tập tạm thời không "
                + "phản hồi. Vui lòng thử lại sau.\","
                + "\"data\":null}")
                .getBytes(java.nio.charset.StandardCharsets.UTF_8);

        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body);
    }
}
