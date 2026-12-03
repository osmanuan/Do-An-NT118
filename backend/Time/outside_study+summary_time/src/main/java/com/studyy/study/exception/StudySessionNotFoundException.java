package com.studyy.study.exception;

/** Khong tim thay phien hoc (hoac khong thuoc user). Tra 404. */
public class StudySessionNotFoundException extends RuntimeException {

    public StudySessionNotFoundException(String message) {
        super(message);
    }
}
