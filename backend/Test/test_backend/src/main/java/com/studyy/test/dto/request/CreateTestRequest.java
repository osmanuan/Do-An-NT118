package com.studyy.test.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateTestRequest(

        @NotBlank(message = "Tên bài kiểm tra không được để trống")
        @Size(
                max = 200,
                message = "Tên bài kiểm tra tối đa 200 ký tự"
        )
        String title,

        @NotBlank(message = "Mô tả không được để trống")
        @Size(
                max = 2000,
                message = "Mô tả tối đa 2000 ký tự"
        )
        String description,

        @NotNull(message = "Thời gian làm bài không được để trống")
        @Positive(message = "Thời gian làm bài phải lớn hơn 0")
        Integer durationSeconds,

        Boolean shuffleQuestions,

        Boolean shuffleAnswers,

        Boolean showResults
) {
}