package com.studyy.flashcard.dto;

import java.time.Instant;

/**
 * Thống kê một bộ thẻ của người gọi: số lượt ôn, tổng thời gian, tiến trình hiện
 * tại của từng thẻ ({@code masteredCards}/{@code reviewCards}) và kết quả lượt gần nhất.
 */
public record FlashcardStatsResponse(
        int cardCount,
        int attempts,
        long totalDurationSeconds,
        int masteredCards,
        int reviewCards,
        int lastMastered,
        int lastReview,
        Instant lastStudiedAt
) {
}
