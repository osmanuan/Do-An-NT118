package com.studyy.test.dto.request;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record UpdateTestRequest(

        @Size(
                min = 1,
                max = 200,
                message = "Tên bài kiểm tra phải từ 1 đến 200 ký tự"
        )
        String title,

        @Size(
                min = 1,
                max = 2000,
                message = "Mô tả phải từ 1 đến 2000 ký tự"
        )
        String description,

        @Positive(message = "Thời gian làm bài phải lớn hơn 0")
        Integer durationSeconds,

        Boolean shuffleQuestions,

        Boolean shuffleAnswers,

        Boolean showResults
) {
}