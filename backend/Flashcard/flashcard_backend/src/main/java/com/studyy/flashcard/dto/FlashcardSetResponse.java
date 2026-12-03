package com.studyy.flashcard.dto;

import com.studyy.flashcard.enums.FlashcardVisibility;

import java.time.Instant;
import java.util.List;

/**
 * Bộ thẻ. {@code cards} rỗng trong danh sách thư viện, đầy đủ khi xem chi tiết;
 * {@code owner} cho biết người gọi có được sửa hay không.
 */
public record FlashcardSetResponse(
        Long id,
        String name,
        String description,
        FlashcardVisibility visibility,
        boolean owner,
        Long folderId,
        int cardCount,
        List<FlashcardResponse> cards,
        Instant createdAt,
        Instant updatedAt
) {
}
