package com.studyy.flashcard.dto;

import com.studyy.flashcard.enums.FlashcardVisibility;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record FlashcardSetRequest(

        @NotBlank(message = "Tên bộ flashcard không được để trống")
        @Size(max = 200, message = "Tên bộ flashcard tối đa 200 ký tự")
        String name,

        @Size(max = 2000, message = "Mô tả tối đa 2000 ký tự")
        String description,

        /** Null được hiểu là {@code PRIVATE}. */
        FlashcardVisibility visibility,

        Long folderId,

        /** Tối đa 500 thẻ; null được hiểu là rỗng. */
        @Valid
        List<FlashcardInput> cards
) {
}
