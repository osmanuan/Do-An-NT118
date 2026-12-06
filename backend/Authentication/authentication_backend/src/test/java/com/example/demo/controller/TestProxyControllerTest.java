package com.example.demo.controller;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TestProxyControllerTest {

    private static final String TOKEN = "test-access-token";

    private HttpServer stub;
    private TestProxyController controller;
    private final Map<String, String> received = new HashMap<>();
    private int responseStatus = 200;
    private String responseBody =
            "{\"success\":true,\"message\":\"ok\",\"data\":{}}";

    @BeforeEach
    void setUp() throws IOException {
        received.clear();
        responseStatus = 200;
        responseBody = "{\"success\":true,\"message\":\"ok\",\"data\":{}}";

        stub = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        stub.createContext("/", exchange -> {
            received.put("method", exchange.getRequestMethod());
            received.put("path", exchange.getRequestURI().getPath());
            received.put("query", String.valueOf(exchange.getRequestURI().getQuery()));
            received.put("authorization",
                    String.valueOf(exchange.getRequestHeaders().getFirst("Authorization")));
            received.put("contentType",
                    String.valueOf(exchange.getRequestHeaders().getFirst("Content-Type")));
            received.put("body", readBody(exchange.getRequestBody()));

            byte[] payload = responseBody.getBytes(StandardCharsets.UTF_8);
            if (responseStatus == 204) {
                exchange.sendResponseHeaders(204, -1);
            } else {
                exchange.getResponseHeaders().set(
                        "Content-Type",
                        "application/json;charset=UTF-8"
                );
                exchange.sendResponseHeaders(responseStatus, payload.length);
                exchange.getResponseBody().write(payload);
            }
            exchange.close();
        });
        stub.start();

        controller = new TestProxyController(
                "http://127.0.0.1:" + stub.getAddress().getPort(),
                2000,
                5000
        );
    }

    @AfterEach
    void tearDown() {
        stub.stop(0);
    }

    @Test
    void forwardsPublicSearchWithoutAuthorization() throws Exception {
        MockHttpServletRequest request =
                new MockHttpServletRequest(
                        "GET",
                        "/api/v1/public/tests"
                );
        request.setQueryString("q=algebra");

        ResponseEntity<byte[]> response = controller.forward(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("GET", received.get("method"));
        assertEquals("/api/v1/public/tests", received.get("path"));
        assertEquals("q=algebra", received.get("query"));
        assertEquals("null", received.get("authorization"));
    }

    @Test
    void forwardsPrivateRequestAndBearerTokenWithoutChangingBody() throws Exception {
        MockHttpServletRequest request =
                new MockHttpServletRequest(
                        "POST",
                        "/api/v1/tests/17/questions"
                );
        request.addHeader("Authorization", "Bearer " + TOKEN);
        request.setContentType(MediaType.APPLICATION_JSON_VALUE);
        request.setContent(
                "{\"content\":\"Question?\"}".getBytes(StandardCharsets.UTF_8)
        );

        ResponseEntity<byte[]> response = controller.forward(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("POST", received.get("method"));
        assertEquals("/api/v1/tests/17/questions", received.get("path"));
        assertEquals("Bearer " + TOKEN, received.get("authorization"));
        assertTrue(received.get("contentType").startsWith("application/json"));
        assertEquals("{\"content\":\"Question?\"}", received.get("body"));
    }

    @Test
    void preservesTestServiceStatusBodyAndContentType() throws Exception {
        responseStatus = 201;
        responseBody = "{\"success\":true,\"message\":\"created\","
                + "\"data\":{\"attemptId\":31}}";

        ResponseEntity<byte[]> response = controller.forward(
                request("POST", "/api/v1/tests/17/attempts")
        );

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(new String(response.getBody(), StandardCharsets.UTF_8)
                .contains("\"attemptId\":31"));
        assertTrue(MediaType.APPLICATION_JSON.isCompatibleWith(
                response.getHeaders().getContentType()
        ));
    }

    @Test
    void noContentRemainsBodyless() throws Exception {
        responseStatus = 204;
        responseBody = "";

        ResponseEntity<byte[]> response = controller.forward(
                request("DELETE", "/api/v1/tests/17")
        );

        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
        assertNull(response.getBody());
    }

    @Test
    void oversizedRequestIsRejectedBeforeForwarding() throws Exception {
        MockHttpServletRequest request =
                request("POST", "/api/v1/tests");
        request.setContent(new byte[TestProxyController.MAX_BODY_SIZE + 1]);

        ResponseEntity<byte[]> response = controller.forward(request);

        assertEquals(HttpStatus.PAYLOAD_TOO_LARGE, response.getStatusCode());
        assertTrue(received.isEmpty());
    }

    @Test
    void patchIsForwardedToTestService() throws Exception {
        MockHttpServletRequest request = request("PATCH", "/api/v1/tests/17");
        request.setContentType(MediaType.APPLICATION_JSON_VALUE);
        request.setContent("{\"title\":\"Moi\"}".getBytes(StandardCharsets.UTF_8));

        ResponseEntity<byte[]> response = controller.forward(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("PATCH", received.get("method"));
        assertEquals("{\"title\":\"Moi\"}", received.get("body"));
    }

    @Test
    void bodyShorterThanContentLengthIsNotForwarded() throws Exception {
        // Client ngat ket noi giua chung: Content-Length khai bao 100 nhung chi toi 14 byte.
        byte[] partial = "{\"title\":\"Mo".getBytes(StandardCharsets.UTF_8);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/tests") {
            @Override
            public long getContentLengthLong() {
                return 100;
            }
        };
        request.addHeader("Authorization", "Bearer " + TOKEN);
        request.setContent(partial);

        ResponseEntity<byte[]> response = controller.forward(request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertTrue(received.isEmpty(), "khong duoc chuyen tiep body bi cat");
    }

    @Test
    void unavailableTestServiceReturns503Envelope() throws Exception {
        TestProxyController offline = new TestProxyController(
                "http://127.0.0.1:1",
                200,
                300
        );

        ResponseEntity<byte[]> response = offline.forward(
                request("GET", "/api/v1/tests/mine")
        );

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        assertNotNull(response.getBody());

        String body = new String(response.getBody(), StandardCharsets.UTF_8);
        assertTrue(body.contains("\"success\":false"));
        assertTrue(body.contains("\"data\":null"));
        assertEquals(
                MediaType.APPLICATION_JSON,
                response.getHeaders().getContentType()
        );
    }

    private static MockHttpServletRequest request(String method, String uri) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, uri);
        request.addHeader("Authorization", "Bearer " + TOKEN);
        return request;
    }

    private static String readBody(InputStream stream) throws IOException {
        byte[] bytes = stream.readAllBytes();
        return bytes.length == 0
                ? ""
                : new String(bytes, StandardCharsets.UTF_8);
    }
}
