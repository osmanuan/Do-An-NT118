package com.studyy.meeting.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Hoi Group service xem nguoi dung co phai thanh vien cua nhom khong. Dung chinh
 * access token cua nguoi dung, nen Group tu ap dung quy tac chan/roi nhom.
 */
@Component
public class GroupMembershipClient {

    record GroupData(boolean joined) {
    }

    record Envelope(GroupData data) {
    }

    private final RestClient restClient;

    public GroupMembershipClient(
            @Value("${app.group.base-url:http://127.0.0.1:8086}") String baseUrl,
            @Value("${app.group.connect-timeout-ms:2000}") int connectTimeoutMs,
            @Value("${app.group.read-timeout-ms:3000}") int readTimeoutMs
    ) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeoutMs);
        factory.setReadTimeout(readTimeoutMs);
        this.restClient = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    /** @throws IllegalStateException khi Group service khong tra loi duoc. */
    public boolean isMember(String bearerToken, long groupId) {
        try {
            Envelope body = restClient.get()
                    .uri("/api/v1/groups/{id}", groupId)
                    .headers(h -> h.setBearerAuth(bearerToken))
                    .retrieve()
                    .body(Envelope.class);
            return body != null && body.data() != null && body.data().joined();
        } catch (RestClientResponseException ex) {
            int status = ex.getStatusCode().value();
            if (status == 404 || status == 403 || status == 401) {
                return false;
            }
            throw new IllegalStateException("Group service lỗi " + status, ex);
        } catch (RestClientException ex) {
            throw new IllegalStateException("Không thể kết nối tới Group service", ex);
        }
    }
}
