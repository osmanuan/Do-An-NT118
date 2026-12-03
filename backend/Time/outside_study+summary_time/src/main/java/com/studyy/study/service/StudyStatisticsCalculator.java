package com.studyy.study.service;

import com.studyy.study.dto.StudyStatisticsResponse;
import com.studyy.study.enums.StudyActivityType;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Cong thoi gian hoc theo ngay, gio va loai hoat dong.
 *
 * <p>Ham thuan, khong cham co so du lieu. Moi doan hoc duoc cat tai moi moc
 * gio (theo mui gio cua nguoi dung), nen mot doan 23:50-00:20 chia dung cho
 * hai ngay, va mot doan qua nhieu gio rơi dung vao tung o gio.
 */
public final class StudyStatisticsCalculator {

    /** Mot doan hoc: {@code [start, end)}. */
    public record Interval(Instant start, Instant end, StudyActivityType type) {
    }

    private static final int HOURS = 24;
    private static final int DAYS = 7;

    private StudyStatisticsCalculator() {
        throw new AssertionError("Khong tao instance cho StudyStatisticsCalculator");
    }

    public static StudyStatisticsResponse compute(
            List<Interval> intervals,
            YearMonth month,
            Instant now,
            ZoneId zone
    ) {

        LocalDate today = now.atZone(zone).toLocalDate();

        Instant monthFrom = month.atDay(1).atStartOfDay(zone).toInstant();
        Instant monthTo = month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant();

        long[] todayByType = new long[StudyActivityType.values().length];
        long[] monthByType = new long[StudyActivityType.values().length];
        long[] monthByHour = new long[HOURS];
        Map<LocalDate, Long> perDay = new HashMap<>();

        for (Interval interval : intervals) {

            Instant cursor = interval.start();
            Instant end = interval.end().isAfter(now) ? now : interval.end();

            int type = interval.type().ordinal();

            while (cursor.isBefore(end)) {

                ZonedDateTime at = cursor.atZone(zone);
                Instant boundary = at.truncatedTo(ChronoUnit.HOURS)
                        .plusHours(1).toInstant();
                Instant sliceEnd = boundary.isBefore(end) ? boundary : end;

                long millis = sliceEnd.toEpochMilli() - cursor.toEpochMilli();
                LocalDate date = at.toLocalDate();

                perDay.merge(date, millis, Long::sum);

                if (date.equals(today)) {
                    todayByType[type] += millis;
                }

                if (!cursor.isBefore(monthFrom) && cursor.isBefore(monthTo)) {
                    monthByType[type] += millis;
                    monthByHour[at.getHour()] += millis;
                }

                cursor = sliceEnd;
            }
        }

        int elapsed = elapsedDays(month, today);

        int active = 0;
        for (int day = 1; day <= month.lengthOfMonth(); day++) {
            Long millis = perDay.get(month.atDay(day));
            if (millis != null && toSeconds(millis) > 0) {
                active++;
            }
        }

        List<Long> hours = new ArrayList<>(HOURS);
        for (long millis : monthByHour) {
            hours.add(toSeconds(millis));
        }

        List<Long> recent = new ArrayList<>(DAYS);
        for (int back = DAYS - 1; back >= 0; back--) {
            recent.add(toSeconds(perDay.getOrDefault(today.minusDays(back), 0L)));
        }

        return new StudyStatisticsResponse(
                month.toString(),
                today,
                toSeconds(sum(todayByType)),
                toSeconds(todayByType[StudyActivityType.FLASHCARD.ordinal()]),
                toSeconds(todayByType[StudyActivityType.TEST.ordinal()]),
                toSeconds(todayByType[StudyActivityType.GROUP_STUDY.ordinal()]),
                toSeconds(todayByType[StudyActivityType.OUTSIDE_STUDY.ordinal()]),
                toSeconds(sum(monthByType)),
                toSeconds(monthByType[StudyActivityType.FLASHCARD.ordinal()]),
                toSeconds(monthByType[StudyActivityType.TEST.ordinal()]),
                toSeconds(monthByType[StudyActivityType.GROUP_STUDY.ordinal()]),
                toSeconds(monthByType[StudyActivityType.OUTSIDE_STUDY.ordinal()]),
                elapsed,
                active,
                hours,
                recent,
                zone.getId(),
                now
        );
    }

    /** Thang hien tai: den het hom nay; thang cu: ca thang; thang tuong lai: 0. */
    static int elapsedDays(YearMonth month, LocalDate today) {

        YearMonth current = YearMonth.from(today);

        if (month.equals(current)) {
            return today.getDayOfMonth();
        }

        return month.isBefore(current) ? month.lengthOfMonth() : 0;
    }

    private static long sum(long[] values) {
        long total = 0L;
        for (long value : values) {
            total += value;
        }
        return total;
    }

    private static long toSeconds(long millis) {
        return Math.round(millis / 1000.0);
    }
}
