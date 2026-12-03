package com.studyy.study.service;

import com.studyy.study.dto.StudyStatisticsResponse;
import com.studyy.study.enums.StudyActivityType;
import com.studyy.study.service.StudyStatisticsCalculator.Interval;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StudyStatisticsCalculatorTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final YearMonth NOV = YearMonth.of(2026, 11);

    /** 16/11/2026 21:00 theo gio Viet Nam. */
    private static final Instant NOW =
            ZonedDateTime.of(2026, 11, 16, 21, 0, 0, 0, ZONE).toInstant();

    private static Instant at(int day, int hour, int minute) {
        return ZonedDateTime.of(2026, 11, day, hour, minute, 0, 0, ZONE).toInstant();
    }

    private static StudyStatisticsResponse compute(Interval... intervals) {
        return StudyStatisticsCalculator.compute(List.of(intervals), NOV, NOW, ZONE);
    }

    @Test
    void emptyInputGivesZerosAndFixedSizedLists() {

        StudyStatisticsResponse r = compute();

        assertEquals(0, r.monthTotalSeconds());
        assertEquals(0, r.monthActiveDays());
        assertEquals(16, r.monthElapsedDays());
        assertEquals(24, r.monthHourSeconds().size());
        assertEquals(7, r.last7DaysSeconds().size());
    }

    @Test
    void splitsByTypeForTodayAndMonth() {

        StudyStatisticsResponse r = compute(
                new Interval(at(16, 8, 0), at(16, 8, 30), StudyActivityType.FLASHCARD),
                new Interval(at(16, 9, 0), at(16, 9, 10), StudyActivityType.TEST),
                new Interval(at(10, 9, 0), at(10, 10, 0), StudyActivityType.GROUP_STUDY)
        );

        assertEquals(1800, r.todayFlashcardSeconds());
        assertEquals(600, r.todayTestSeconds());
        assertEquals(2400, r.todayTotalSeconds());
        assertEquals(0, r.todayGroupStudySeconds());

        assertEquals(3600, r.monthGroupStudySeconds());
        assertEquals(6000, r.monthTotalSeconds());
        assertEquals(2, r.monthActiveDays());
    }

    @Test
    void sessionAcrossMidnightIsSplitBetweenTwoDays() {

        StudyStatisticsResponse r = compute(
                new Interval(at(15, 23, 50), at(16, 0, 20), StudyActivityType.OUTSIDE_STUDY)
        );

        assertEquals(1200, r.todayTotalSeconds());
        assertEquals(1800, r.monthTotalSeconds());
        assertEquals(2, r.monthActiveDays());

        List<Long> recent = r.last7DaysSeconds();
        assertEquals(600, recent.get(5));
        assertEquals(1200, recent.get(6));
    }

    @Test
    void sessionSpanningHoursFillsEachHourBucket() {

        StudyStatisticsResponse r = compute(
                new Interval(at(12, 8, 30), at(12, 10, 15), StudyActivityType.FLASHCARD)
        );

        assertEquals(1800, r.monthHourSeconds().get(8));
        assertEquals(3600, r.monthHourSeconds().get(9));
        assertEquals(900, r.monthHourSeconds().get(10));
        assertEquals(0, r.monthHourSeconds().get(11));
    }

    @Test
    void intervalIsClippedAtNow() {

        StudyStatisticsResponse r = compute(
                new Interval(at(16, 20, 30), at(16, 23, 0), StudyActivityType.TEST)
        );

        assertEquals(1800, r.todayTotalSeconds());
    }

    @Test
    void pastMonthCountsAllDaysAndIgnoresOtherMonths() {

        StudyStatisticsResponse r = StudyStatisticsCalculator.compute(
                List.of(
                        new Interval(
                                ZonedDateTime.of(2026, 10, 5, 9, 0, 0, 0, ZONE).toInstant(),
                                ZonedDateTime.of(2026, 10, 5, 10, 0, 0, 0, ZONE).toInstant(),
                                StudyActivityType.FLASHCARD),
                        new Interval(at(3, 9, 0), at(3, 10, 0), StudyActivityType.FLASHCARD)
                ),
                YearMonth.of(2026, 10),
                NOW,
                ZONE
        );

        assertEquals(31, r.monthElapsedDays());
        assertEquals(3600, r.monthTotalSeconds());
        assertEquals(1, r.monthActiveDays());
        assertEquals(0, r.todayTotalSeconds());
    }
}
