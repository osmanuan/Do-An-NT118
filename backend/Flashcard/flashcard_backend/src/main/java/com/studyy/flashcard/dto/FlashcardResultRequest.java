package com.studyy.flashcard.dto;

import java.util.List;

/** Kết quả một lượt học: thẻ đã thuộc, thẻ cần ôn lại, thời gian và phiên học liên quan. */
public record FlashcardResultRequest(
        List<Long> masteredCardIds,
        List<Long> reviewCardIds,
        Long durationSeconds,
        Long studySessionId
) {
}
