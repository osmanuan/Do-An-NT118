package com.studyy.test.dto.response;

public record TestSummaryResponse(

        Long id,

        String code,

        String title,

        String description,

        Integer durationSeconds,

        Integer questionCount,

        boolean shuffleQuestions,

        boolean shuffleAnswers,

        boolean showResults
) {
}