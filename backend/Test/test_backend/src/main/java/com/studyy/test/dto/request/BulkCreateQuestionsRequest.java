package com.studyy.test.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record BulkCreateQuestionsRequest(
        @NotEmpty(message = "Danh sách câu hỏi không được để trống")
        List<@Valid BulkQuestionRequest> questions
) {
}
