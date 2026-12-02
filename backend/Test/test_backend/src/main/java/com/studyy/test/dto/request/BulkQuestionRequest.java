package com.studyy.test.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record BulkQuestionRequest(
        @NotBlank(message = "Nội dung câu hỏi không được để trống")
        String content,

        @NotEmpty(message = "Câu hỏi phải có ít nhất 2 đáp án")
        @Size(min = 2, message = "Câu hỏi phải có ít nhất 2 đáp án")
        List<@Valid BulkOptionRequest> options
) {
}
