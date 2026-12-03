package com.studyy.study.dto;

import com.studyy.study.enums.ScheduleRecurrence;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record ScheduleEventRequest(

        @NotBlank(message = "Tiêu đề sự kiện không được để trống")
        @Size(max = 200, message = "Tiêu đề tối đa 200 ký tự")
        String title,

        @Size(max = 2000, message = "Ghi chú tối đa 2000 ký tự")
        String note,

        @NotNull(message = "Thời gian bắt đầu không được để trống")
        Instant startAt,

        @NotNull(message = "Thời gian kết thúc không được để trống")
        Instant endAt,

        @Min(value = 0, message = "Màu không hợp lệ")
        @Max(value = 100, message = "Màu không hợp lệ")
        Integer colorKey,

        /** Null được hiểu là {@code NONE}. */
        ScheduleRecurrence recurrence,

        /** 1 = thứ 2 ... 7 = chủ nhật; chỉ dùng khi {@code CUSTOM}. */
        List<Integer> weekdays,

        /** Ngày cụ thể (yyyy-MM-dd); chỉ dùng khi {@code CUSTOM}, ưu tiên hơn {@code weekdays}. */
        @Size(max = 366, message = "Tối đa 366 ngày cụ thể")
        List<LocalDate> customDates,

        @PositiveOrZero(message = "Số phút nhắc trước không được âm")
        @Max(value = 40320, message = "Nhắc trước tối đa 4 tuần")
        Integer reminderMinutes
) {
}
