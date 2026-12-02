package com.studyy.test.exception.handler;

import com.studyy.test.dto.response.ApiErrorResponse;
import com.studyy.test.exception.AuthServiceUnavailableException;
import com.studyy.test.exception.TestNotFoundException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
    }

    @Test
    void authServiceUnavailableShouldReturn503WithoutExposingCause() {
        AuthServiceUnavailableException exception =
                new AuthServiceUnavailableException(
                        new IllegalStateException("internal host and port")
                );

        ResponseEntity<ApiErrorResponse> response =
                handler.handleAuthServiceUnavailable(exception);

        assertEquals(
                HttpStatus.SERVICE_UNAVAILABLE,
                response.getStatusCode()
        );
        assertNotNull(response.getBody());
        assertFalse(response.getBody().success());
        assertEquals(
                "Dịch vụ xác thực tạm thời không khả dụng",
                response.getBody().message()
        );
        assertNull(response.getBody().errors());
        assertNotNull(response.getBody().timestamp());
        assertFalse(
                response.getBody().message().contains("internal host and port")
        );
    }

    @Test
    void notFoundExceptionShouldReturn404() {
        ResponseEntity<ApiErrorResponse> response =
                handler.handleNotFound(
                        new TestNotFoundException(123L)
                );

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNotNull(response.getBody());
        assertFalse(response.getBody().success());
        assertTrue(response.getBody().message().contains("123"));
        assertNotNull(response.getBody().timestamp());
    }

    @Test
    void unexpectedExceptionShouldReturnGeneric500Message() {
        ResponseEntity<ApiErrorResponse> response =
                handler.handleUnexpected(
                        new RuntimeException("database password leaked")
                );

        assertEquals(
                HttpStatus.INTERNAL_SERVER_ERROR,
                response.getStatusCode()
        );
        assertNotNull(response.getBody());
        assertFalse(response.getBody().success());
        assertEquals(
                "Đã xảy ra lỗi phía máy chủ",
                response.getBody().message()
        );
        assertFalse(
                response.getBody().message().contains("database password leaked")
        );
    }
}
