package com.studyy.test.dto.response;

import java.time.Instant;

public record AttemptMineItemResponse(
        Long attemptId,
        Long testId,
        String title,
        Integer correctCount,
        Integer totalQuestions,
        Instant submittedAt
) {
}
