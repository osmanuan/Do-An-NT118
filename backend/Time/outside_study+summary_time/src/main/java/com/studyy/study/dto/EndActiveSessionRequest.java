package com.studyy.study.dto;

import jakarta.validation.constraints.NotNull;

public record EndActiveSessionRequest(

        @NotNull(message = "userId không được để trống")
        Long userId

) {
}