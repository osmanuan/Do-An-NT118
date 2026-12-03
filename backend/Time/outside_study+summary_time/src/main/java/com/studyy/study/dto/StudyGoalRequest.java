package com.studyy.study.dto;

import com.studyy.study.enums.GoalScope;
import com.studyy.study.enums.StudyActivityType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.time.LocalDate;

public record StudyGoalRequest(

        @NotNull(message = "Phạm vi mục tiêu không được để trống")
        GoalScope scope,

        /** Bắt buộc khi {@code DAILY}. */
        LocalDate goalDate,

        /** 1 = thứ 2 ... 7 = chủ nhật; bắt buộc khi {@code WEEKLY}. */
        Integer weekday,

        @NotNull(message = "Loại mục tiêu không được để trống")
        StudyActivityType goalType,

        @PositiveOrZero(message = "Thời gian mục tiêu không được âm")
        @Max(value = 86_400, message = "Thời gian mục tiêu tối đa 24 giờ")
        Long targetSeconds,

        @PositiveOrZero(message = "Số lượng mục tiêu không được âm")
        @Max(value = 10_000, message = "Số lượng mục tiêu quá lớn")
        Integer targetCount,

        Boolean repeatInDay
) {
}
