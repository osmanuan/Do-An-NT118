package com.studyy.flashcard.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Kiem tra access token con hieu luc hay khong bang cach hoi auth service.
 *
 * <p>Luu y ve timeout: truoc day {@code RestClient} khong dat timeout, nen
 * khi auth service cham hoac treo, MOI request cua study service se treo
 * theo va can kiet thread pool. Dat timeout ngan (2s/3s) de fail fast.
 */
@Component
public class AuthSessionValidator {

    private final RestClient restClient;

    public AuthSessionValidator(
            @Value("${app.auth.base-url}") String authBaseUrl,
            @Value("${app.auth.connect-timeout-ms:2000}") int connectTimeoutMs,
            @Value("${app.auth.read-timeout-ms:3000}") int readTimeoutMs
    ) {

        SimpleClientHttpRequestFactory factory =
                new SimpleClientHttpRequestFactory();

        factory.setConnectTimeout(connectTimeoutMs);
        factory.setReadTimeout(readTimeoutMs);

        this.restClient = RestClient.builder()
                .baseUrl(authBaseUrl)
                .requestFactory(factory)
                .build();
    }

    public boolean isSessionActive(String accessToken) {

        try {
            var response = restClient
                    .get()
                    .uri("/api/v1/auth/me")
                    .headers(headers ->
                            headers.setBearerAuth(accessToken)
                    )
                    .retrieve()
                    .toBodilessEntity();

            return response.getStatusCode().is2xxSuccessful();

        } catch (RestClientResponseException ex) {

            int status = ex.getStatusCode().value();

            if (status == 401 || status == 403) {
                return false;
            }

            throw new IllegalStateException(
                    "Authentication Service không thể xác thực phiên",
                    ex
            );

        } catch (RestClientException ex) {

            throw new IllegalStateException(
                    "Không thể kết nối tới Authentication Service",
                    ex
            );
        }
    }
}
