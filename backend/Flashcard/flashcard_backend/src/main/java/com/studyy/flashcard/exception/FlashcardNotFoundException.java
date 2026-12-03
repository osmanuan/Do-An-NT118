package com.studyy.flashcard.exception;

/** Bộ thẻ, thẻ hoặc thư mục không tồn tại hoặc người dùng không được phép truy cập. Trả 404. */
public class FlashcardNotFoundException extends RuntimeException {

    public FlashcardNotFoundException(String message) {
        super(message);
    }
}
