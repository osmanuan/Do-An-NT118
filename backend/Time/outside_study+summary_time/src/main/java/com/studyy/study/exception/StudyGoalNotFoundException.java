package com.studyy.study.exception;

/** Không tìm thấy mục tiêu (hoặc không thuộc user). Trả 404. */
public class StudyGoalNotFoundException extends RuntimeException {

    public StudyGoalNotFoundException(String message) {
        super(message);
    }
}
