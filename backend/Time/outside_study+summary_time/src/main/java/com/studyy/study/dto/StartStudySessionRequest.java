package com.studyy.study.dto;

import com.studyy.study.enums.StudyActivityType;
import jakarta.validation.constraints.NotNull;

public record StartStudySessionRequest(

        @NotNull(message = "Loại hoạt động học không được để trống")
        StudyActivityType activityType

) {
}