package com.studyy.meeting.dto;

public record ApiResponse<T>(
        boolean success,
        String message,
        T data
) {
}