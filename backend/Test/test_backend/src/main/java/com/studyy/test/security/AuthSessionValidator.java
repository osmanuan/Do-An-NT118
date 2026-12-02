
package com.studyy.test.security;

import com.studyy.test.exception.AuthServiceUnavailableException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;

import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Component
public class AuthSessionValidator {

    private final RestClient restClient;

    public AuthSessionValidator(
            @Value("${app.auth.base-url}")
            String authBaseUrl,

            @Value("${app.auth.connect-timeout-ms:2000}")
            int connectTimeoutMs,

            @Value("${app.auth.read-timeout-ms:3000}")
            int readTimeoutMs
    ) {

        if (connectTimeoutMs <= 0 || readTimeoutMs <= 0) {
            throw new IllegalArgumentException(
                    "Auth timeout phải lớn hơn 0"
            );
        }

        SimpleClientHttpRequestFactory requestFactory =
                new SimpleClientHttpRequestFactory();

        requestFactory.setConnectTimeout(connectTimeoutMs);
        requestFactory.setReadTimeout(readTimeoutMs);

        this.restClient = RestClient.builder()
                .baseUrl(authBaseUrl)
                .requestFactory(requestFactory)
                .build();
    }

    /**
     * Kiểm tra Access Token có còn session hợp lệ trong Auth hay không.
     *
     * Auth trả 2xx:
     *      Session hợp lệ.
     *
     * Auth trả 401/403:
     *      Token/session không còn hợp lệ.
     *
     * Auth trả lỗi khác hoặc không kết nối được:
     *      Auth Service không khả dụng.
     */
    public boolean isSessionActive(String accessToken) {

        try {

            restClient
                    .get()
                    .uri("/api/v1/auth/me")
                    .headers(headers ->
                            headers.setBearerAuth(accessToken)
                    )
                    .retrieve()
                    .toBodilessEntity();

            return true;

        } catch (RestClientResponseException exception) {

            int status = exception.getStatusCode().value();

            if (status == 401 || status == 403) {
                return false;
            }

            throw new AuthServiceUnavailableException(
                    exception
            );

        } catch (RestClientException exception) {

            throw new AuthServiceUnavailableException(
                    exception
            );
        }
    }
}
