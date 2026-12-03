package com.studyy.study.enums;

/** Kiểu lặp của sự kiện lịch, khớp {@code CalendarEvent.Recurrence} của app. */
public enum ScheduleRecurrence {
    /** Chỉ diễn ra đúng ngày bắt đầu. */
    NONE,
    /** Lặp mỗi ngày kể từ ngày bắt đầu. */
    DAILY,
    /** Lặp theo đúng thứ của ngày bắt đầu. */
    WEEKLY,
    /** Lặp theo danh sách thứ ({@code weekdays}, 1 = thứ 2 ... 7 = chủ nhật). */
    CUSTOM
}
