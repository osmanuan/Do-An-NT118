package com.studyy.test.dto.response;

import java.time.Instant;
import java.util.Map;

public record ApiErrorResponse(

        boolean success,

        String message,

        Object data,

        Map<String, String> errors,

        Instant timestamp
) {

    public static ApiErrorResponse of(
            String message
    ) {
        return new ApiErrorResponse(
                false,
                message,
                null,
                null,
                Instant.now()
        );
    }

    public static ApiErrorResponse validation(
            String message,
            Map<String, String> errors
    ) {
        return new ApiErrorResponse(
                false,
                message,
                null,
                errors,
                Instant.now()
        );
    }
}