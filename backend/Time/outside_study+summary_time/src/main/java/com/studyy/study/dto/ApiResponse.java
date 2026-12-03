package com.studyy.study.dto;

public record ApiResponse<T>(
        boolean success,
        String message,
        T data
) {
}