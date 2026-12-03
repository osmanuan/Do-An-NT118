package com.studyy.flashcard.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Nội dung một thẻ khi tạo hoặc sửa. */
public record FlashcardInput(

        @NotBlank(message = "Thuật ngữ không được để trống")
        @Size(max = 500, message = "Thuật ngữ tối đa 500 ký tự")
        String term,

        @NotBlank(message = "Định nghĩa không được để trống")
        @Size(max = 2000, message = "Định nghĩa tối đa 2000 ký tự")
        String definition
) {
}
