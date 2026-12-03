package com.studyy.study.exception;

/** Sự kiện lịch thuộc về user khác. Trả 404 để không lộ việc id có tồn tại. */
public class ScheduleEventNotFoundException extends RuntimeException {

    public ScheduleEventNotFoundException(String message) {
        super(message);
    }
}
