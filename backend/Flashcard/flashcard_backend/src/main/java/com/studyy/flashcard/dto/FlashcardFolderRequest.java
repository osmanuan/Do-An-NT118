package com.studyy.flashcard.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record FlashcardFolderRequest(

        @NotBlank(message = "Tên thư mục không được để trống")
        @Size(max = 100, message = "Tên thư mục tối đa 100 ký tự")
        String name
) {
}
