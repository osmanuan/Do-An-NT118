package com.studyy.study.enums;

/** Nguồn gốc của sự kiện lịch. */
public enum ScheduleSource {
    /** Tạo trong app StudyY. */
    APP,
    /** Đọc từ lịch của thiết bị (CalendarContract). */
    DEVICE,
    /** Lấy từ Google Calendar (chưa dùng ở đợt này). */
    GOOGLE
}
