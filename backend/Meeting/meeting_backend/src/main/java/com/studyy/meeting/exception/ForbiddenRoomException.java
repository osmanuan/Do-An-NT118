package com.studyy.meeting.exception;

public class ForbiddenRoomException extends RuntimeException {
    public ForbiddenRoomException(String message) {
        super(message);
    }
}
