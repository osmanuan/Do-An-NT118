package com.studyy.test.dto.response;

import java.time.Instant;
import java.util.List;

public record PublicTestDetailResponse(

        Long id,

        String code,

        String title,

        String description,

        Integer durationSeconds,

        Integer questionCount,

        Instant publishedAt,

        boolean shuffleQuestions,

        boolean shuffleAnswers,

        boolean showResults,

        List<PublicQuestionResponse> questions
) {
}