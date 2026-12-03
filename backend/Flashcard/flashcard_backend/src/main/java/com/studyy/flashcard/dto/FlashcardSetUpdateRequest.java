package com.studyy.flashcard.dto;

import com.studyy.flashcard.enums.FlashcardVisibility;
import jakarta.validation.constraints.Size;

/** Sửa thông tin bộ thẻ. Trường null giữ nguyên giá trị cũ. Thẻ sửa qua endpoint riêng. */
public record FlashcardSetUpdateRequest(

        @Size(max = 200, message = "Tên bộ flashcard tối đa 200 ký tự")
        String name,

        @Size(max = 2000, message = "Mô tả tối đa 2000 ký tự")
        String description,

        FlashcardVisibility visibility,

        Long folderId
) {
}
