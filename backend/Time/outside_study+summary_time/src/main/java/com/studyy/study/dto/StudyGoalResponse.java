package com.studyy.study.dto;

import com.studyy.study.enums.GoalScope;
import com.studyy.study.enums.StudyActivityType;

import java.time.LocalDate;

/**
 * Một mục tiêu kèm tiến độ.
 *
 * <p>{@code progressSeconds} là tổng giây của các phiên COMPLETED cùng loại,
 * bắt đầu trong ngày đang xét (theo múi giờ client gửi lên). Mục tiêu WEEKLY
 * tính tiến độ cho ngày được hỏi, hoặc lần xuất hiện gần nhất khi vừa tạo/sửa.
 */
public record StudyGoalResponse(
        Long id,
        GoalScope scope,
        LocalDate goalDate,
        Integer weekday,
        StudyActivityType goalType,
        long targetSeconds,
        int targetCount,
        boolean repeatInDay,
        long progressSeconds
) {
}
