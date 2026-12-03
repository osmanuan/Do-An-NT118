package com.studyy.study.dto;

import java.time.LocalDate;

/** Tóm tắt một ngày trong tuần để tô màu ô thứ (xám = chưa có mục tiêu). */
public record StudyGoalWeekDay(
        LocalDate date,
        boolean hasGoal,
        long targetSeconds
) {
}
