package com.studyy.flashcard.dto;

public record ApiResponse<T>(
        boolean success,
        String message,
        T data
) {
}