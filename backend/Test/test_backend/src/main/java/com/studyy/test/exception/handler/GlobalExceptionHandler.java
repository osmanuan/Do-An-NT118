package com.studyy.test.exception.handler;

import com.studyy.test.dto.response.ApiErrorResponse;
import com.studyy.test.exception.*;

import org.springframework.dao.DataIntegrityViolationException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    /*
     * =========================================================
     * 503 - DEPENDENCY UNAVAILABLE
     * =========================================================
     */

    @ExceptionHandler(
            AuthServiceUnavailableException.class
    )
    public ResponseEntity<ApiErrorResponse> handleAuthServiceUnavailable(
            AuthServiceUnavailableException exception
    ) {

        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(
                        ApiErrorResponse.of(
                                "Dịch vụ xác thực tạm thời không khả dụng"
                        )
                );
    }

    /*
     * =========================================================
     * 404 - NOT FOUND
     * =========================================================
     */

    @ExceptionHandler({
            TestNotFoundException.class,
            QuestionNotFoundException.class,
            OptionNotFoundException.class,
            AttemptNotFoundException.class
    })
    public ResponseEntity<ApiErrorResponse> handleNotFound(
            RuntimeException exception
    ) {

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(
                        ApiErrorResponse.of(
                                exception.getMessage()
                        )
                );
    }

    /*
     * =========================================================
     * 403 - FORBIDDEN
     * =========================================================
     */

    @ExceptionHandler(
            TestAccessDeniedException.class
    )
    public ResponseEntity<ApiErrorResponse> handleForbidden(
            TestAccessDeniedException exception
    ) {

        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(
                        ApiErrorResponse.of(
                                exception.getMessage()
                        )
                );
    }

    /*
     * =========================================================
     * 400 - BAD REQUEST
     * =========================================================
     */

    @ExceptionHandler({
            TestPublishValidationException.class,
            IllegalArgumentException.class
    })
    public ResponseEntity<ApiErrorResponse> handleBadRequest(
            RuntimeException exception
    ) {

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(
                        ApiErrorResponse.of(
                                exception.getMessage()
                        )
                );
    }

    /*
     * =========================================================
     * 409 - CONFLICT
     * =========================================================
     */

    @ExceptionHandler({
            TestModificationNotAllowedException.class,
            AttemptExpiredException.class,
            AttemptNotInProgressException.class,
            AttemptNotSubmittedException.class,
            IllegalStateException.class
    })
    public ResponseEntity<ApiErrorResponse> handleConflict(
            RuntimeException exception
    ) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(
                        ApiErrorResponse.of(
                                exception.getMessage()
                        )
                );
    }

    /*
     * =========================================================
     * DATABASE CONSTRAINT
     * =========================================================
     */

    @ExceptionHandler(
            DataIntegrityViolationException.class
    )
    public ResponseEntity<ApiErrorResponse>
    handleDataIntegrityViolation(
            DataIntegrityViolationException exception
    ) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(
                        ApiErrorResponse.of(
                                "Dữ liệu bị xung đột hoặc vi phạm ràng buộc"
                        )
                );
    }

    /*
     * =========================================================
     * DTO VALIDATION
     * =========================================================
     */

    @ExceptionHandler(
            MethodArgumentNotValidException.class
    )
    public ResponseEntity<ApiErrorResponse> handleValidation(
            MethodArgumentNotValidException exception
    ) {

        Map<String, String> errors =
                new LinkedHashMap<>();

        exception
                .getBindingResult()
                .getFieldErrors()
                .forEach(
                        error ->
                                errors.putIfAbsent(
                                        error.getField(),
                                        error.getDefaultMessage()
                                )
                );

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(
                        ApiErrorResponse.validation(
                                "Dữ liệu đầu vào không hợp lệ",
                                errors
                        )
                );
    }

    /*
     * =========================================================
     * 500 - UNKNOWN ERROR
     * =========================================================
     */

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpected(
            Exception exception
    ) {

        return ResponseEntity
                .status(
                        HttpStatus.INTERNAL_SERVER_ERROR
                )
                .body(
                        ApiErrorResponse.of(
                                "Đã xảy ra lỗi phía máy chủ"
                        )
                );
    }
}