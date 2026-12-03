package com.studyy.study.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.PositiveOrZero;

/** Chỉ cho sửa các chỉ số; trường nào null thì giữ nguyên. */
public record UpdateStudyGoalRequest(

        @PositiveOrZero(message = "Thời gian mục tiêu không được âm")
        @Max(value = 86_400, message = "Thời gian mục tiêu tối đa 24 giờ")
        Long targetSeconds,

        @PositiveOrZero(message = "Số lượng mục tiêu không được âm")
        @Max(value = 10_000, message = "Số lượng mục tiêu quá lớn")
        Integer targetCount,

        Boolean repeatInDay
) {
}
