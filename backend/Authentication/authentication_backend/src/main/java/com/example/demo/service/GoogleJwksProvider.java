package com.example.demo.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Tai bo khoa cong khai (JWKS) cua Google.
 *
 * Tach rieng thanh mot bean de:
 *  - de thay the bang mock trong test (khong can goi Internet), va
 *  - de {@link GoogleTokenVerifier} chi lo phan xac minh chu ky.
 */
@Component
public class GoogleJwksProvider {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(8);

    private volatile HttpClient httpClient;
    private final URI jwksUri;

    public GoogleJwksProvider(
            @Value("${app.google.jwks-uri:https://www.googleapis.com/oauth2/v3/certs}")
            String jwksUri
    ) {
        this.jwksUri = URI.create(jwksUri);
    }

    /**
     * Khoi tao HttpClient khi that su can tai JWKS, khong lam hong startup
     * cua service neu moi truong chay khong cho phep Java mo kenh loopback.
     */
    private HttpClient httpClient() {

        HttpClient client = httpClient;

        if (client != null) {
            return client;
        }

        synchronized (this) {
            if (httpClient == null) {
                httpClient = HttpClient.newBuilder()
                        .connectTimeout(CONNECT_TIMEOUT)
                        .followRedirects(HttpClient.Redirect.NORMAL)
                        .build();
            }

            return httpClient;
        }
    }

    /**
     * Tra ve nguyen van JSON cua JWKS.
     *
     * @throws IllegalStateException khi khong lay duoc khoa
     */
    public String fetchJwksJson() {

        HttpRequest request = HttpRequest.newBuilder(jwksUri)
                .timeout(REQUEST_TIMEOUT)
                .header("Accept", "application/json")
                .GET()
                .build();

        try {
            HttpResponse<String> response = httpClient().send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() != 200
                    || response.body() == null
                    || response.body().isBlank()) {

                throw new IllegalStateException(
                        "Không tải được khoá công khai của Google (HTTP "
                                + response.statusCode() + ")"
                );
            }

            return response.body();

        } catch (IOException ex) {
            throw new IllegalStateException(
                    "Không kết nối được tới máy chủ Google",
                    ex
            );
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(
                    "Bị ngắt khi tải khoá công khai của Google",
                    ex
            );
        }
    }
}
