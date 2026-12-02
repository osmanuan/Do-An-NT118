package com.studyy.test.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record BulkOptionRequest(
        @NotBlank(message = "Nội dung đáp án không được để trống")
        String content,

        @NotNull(message = "Phải xác định đáp án đúng hay sai")
        Boolean correct
) {
}
