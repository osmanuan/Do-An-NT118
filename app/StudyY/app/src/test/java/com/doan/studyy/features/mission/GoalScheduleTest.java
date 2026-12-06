package com.doan.studyy.features.mission;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.doan.studyy.features.mission.data.GoalSchedule;

import org.junit.Test;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;

/** Quy tắc lặp mục tiêu: một ngày, các thứ trong tuần (trừ thứ không chọn), hoặc ngày tùy chọn. */
public class GoalScheduleTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 5); // Thứ Bảy

    private static Set<Integer> days(Integer... d) {
        return new HashSet<>(Arrays.asList(d));
    }

    private static Set<LocalDate> dates(LocalDate... d) {
        return new TreeSet<>(Arrays.asList(d));
    }

    @Test
    public void onceUsesSelectedDateAsOneDailySlot() {
        GoalSchedule.Plan plan = GoalSchedule.plan(
                GoalSchedule.Mode.ONCE, TODAY.plusDays(2), days(), dates(), TODAY);
        assertTrue(plan.isOk());
        assertEquals(1, plan.getSlots().size());
        assertFalse(plan.getSlots().get(0).isWeekly());
        assertEquals(TODAY.plusDays(2), plan.getSlots().get(0).getDate());
    }

    @Test
    public void onceTodayIsAllowedPastAndTooFarAreRejected() {
        assertTrue(GoalSchedule.plan(GoalSchedule.Mode.ONCE, TODAY, days(), dates(), TODAY).isOk());
        assertFalse(GoalSchedule.plan(
                GoalSchedule.Mode.ONCE, TODAY.minusDays(1), days(), dates(), TODAY).isOk());
        assertTrue(GoalSchedule.plan(
                GoalSchedule.Mode.ONCE, TODAY.plusDays(366), days(), dates(), TODAY).isOk());
        assertFalse(GoalSchedule.plan(
                GoalSchedule.Mode.ONCE, TODAY.plusDays(367), days(), dates(), TODAY).isOk());
    }

    @Test
    public void weekdaysMakeOneWeeklySlotPerCheckedDaySorted() {
        GoalSchedule.Plan plan = GoalSchedule.plan(
                GoalSchedule.Mode.WEEKDAYS, TODAY, days(5, 1, 3), dates(), TODAY);
        assertTrue(plan.isOk());
        assertEquals(3, plan.getSlots().size());
        assertEquals(Integer.valueOf(1), plan.getSlots().get(0).getWeekday());
        assertEquals(Integer.valueOf(3), plan.getSlots().get(1).getWeekday());
        assertEquals(Integer.valueOf(5), plan.getSlots().get(2).getWeekday());
        assertTrue(plan.getSlots().get(0).isWeekly());
    }

    @Test
    public void weekdaysNeedAtLeastOneAndInRange() {
        GoalSchedule.Plan none = GoalSchedule.plan(
                GoalSchedule.Mode.WEEKDAYS, TODAY, days(), dates(), TODAY);
        assertFalse(none.isOk());
        assertNotNull(none.getError());
        assertFalse(GoalSchedule.plan(
                GoalSchedule.Mode.WEEKDAYS, TODAY, days(0), dates(), TODAY).isOk());
        assertFalse(GoalSchedule.plan(
                GoalSchedule.Mode.WEEKDAYS, TODAY, days(8), dates(), TODAY).isOk());
    }

    @Test
    public void presetsCoverTheExpectedDays() {
        assertEquals(days(1, 2, 3, 4, 5), GoalSchedule.WORKDAYS);
        assertEquals(days(6, 7), GoalSchedule.WEEKEND);
        assertEquals(days(1, 2, 3, 4, 5, 6, 7), GoalSchedule.EVERY_DAY);
    }

    @Test
    public void customDatesMakeDailySlotsSortedAndSkipNothing() {
        GoalSchedule.Plan plan = GoalSchedule.plan(
                GoalSchedule.Mode.DATES, TODAY,
                days(), dates(TODAY.plusDays(9), TODAY, TODAY.plusDays(3)), TODAY);
        assertTrue(plan.isOk());
        assertEquals(3, plan.getSlots().size());
        assertEquals(TODAY, plan.getSlots().get(0).getDate());
        assertEquals(TODAY.plusDays(3), plan.getSlots().get(1).getDate());
        assertEquals(TODAY.plusDays(9), plan.getSlots().get(2).getDate());
    }

    @Test
    public void customDatesRejectEmptyPastFarAndTooMany() {
        assertFalse(GoalSchedule.plan(
                GoalSchedule.Mode.DATES, TODAY, days(), dates(), TODAY).isOk());
        assertFalse(GoalSchedule.plan(
                GoalSchedule.Mode.DATES, TODAY, days(), dates(TODAY.minusDays(1)), TODAY).isOk());
        assertFalse(GoalSchedule.plan(
                GoalSchedule.Mode.DATES, TODAY, days(), dates(TODAY.plusDays(400)), TODAY).isOk());

        Set<LocalDate> many = new TreeSet<>();
        for (int i = 0; i <= GoalSchedule.MAX_DATES; i++) {
            many.add(TODAY.plusDays(i));
        }
        assertFalse(GoalSchedule.plan(GoalSchedule.Mode.DATES, TODAY, days(), many, TODAY).isOk());
        many.remove(TODAY);
        assertTrue(GoalSchedule.plan(GoalSchedule.Mode.DATES, TODAY, days(), many, TODAY).isOk());
    }

    @Test
    public void weekdayNames() {
        assertEquals("Thứ Hai", GoalSchedule.weekdayName(1));
        assertEquals("Chủ nhật", GoalSchedule.weekdayName(7));
        assertEquals("T2", GoalSchedule.weekdayShort(1));
        assertEquals("CN", GoalSchedule.weekdayShort(7));
    }

    @Test
    public void batchSummaryTexts() {
        assertEquals("Đã thêm 3 mục tiêu", new GoalSchedule.BatchResult(3, 0, null).summary());
        assertEquals("Đã thêm 2 mục tiêu, bỏ qua 1 mục đã có",
                new GoalSchedule.BatchResult(2, 1, null).summary());
        assertEquals("Các mục tiêu này đã có sẵn",
                new GoalSchedule.BatchResult(0, 2, null).summary());
        assertEquals("Lỗi mạng", new GoalSchedule.BatchResult(0, 0, "Lỗi mạng").summary());
        assertTrue(new GoalSchedule.BatchResult(1, 0, "Lỗi mạng").summary().contains("Lỗi mạng"));
        assertTrue(new GoalSchedule.BatchResult(2, 1, null).isSuccess());
        assertFalse(new GoalSchedule.BatchResult(0, 0, "x").isSuccess());
    }
}
