package com.studyy.flashcard.dto;

import java.util.List;

/** Một trang thư viện; {@code total} là tổng số bộ khớp bộ lọc. */
public record FlashcardPage(List<FlashcardSetResponse> items, long total, int page, int size) {
}
