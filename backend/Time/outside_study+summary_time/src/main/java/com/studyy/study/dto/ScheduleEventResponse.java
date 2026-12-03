package com.studyy.study.dto;

import com.studyy.study.enums.ScheduleRecurrence;
import com.studyy.study.enums.ScheduleSource;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record ScheduleEventResponse(
        UUID id,
        String title,
        String note,
        Instant startAt,
        Instant endAt,
        int colorKey,
        ScheduleRecurrence recurrence,
        List<Integer> weekdays,
        List<LocalDate> customDates,
        Integer reminderMinutes,
        ScheduleSource source,
        String externalId,
        Instant updatedAt
) {
}
