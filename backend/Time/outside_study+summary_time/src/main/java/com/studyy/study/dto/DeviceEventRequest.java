package com.studyy.study.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Một sự kiện đọc từ lịch thiết bị; {@code externalId} là id trong CalendarProvider. */
public record DeviceEventRequest(

        @NotBlank(message = "externalId không được để trống")
        @Size(max = 128, message = "externalId tối đa 128 ký tự")
        String externalId,

        @NotNull(message = "Thiếu nội dung sự kiện")
        @Valid
        ScheduleEventRequest event
) {
}
