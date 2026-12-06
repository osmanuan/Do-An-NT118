package com.doan.studyy.features.mission.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/**
 * Lịch lặp của mục tiêu, thuần Java để unit test JVM.
 *
 * <p>Server chỉ có hai loại mục tiêu: một ngày cụ thể (DAILY) và lặp theo một thứ (WEEKLY).
 * "Các thứ trong tuần" và "ngày tùy chọn" được tách thành nhiều mục tiêu như vậy, nên
 * không cần đổi backend. Quy ước thứ: 1 = Thứ Hai ... 7 = Chủ nhật.
 */
public final class GoalSchedule {

    /** Server chỉ nhận ngày trong vòng 1 năm tới. */
    public static final int MAX_DAYS_AHEAD = 366;
    /** Tối đa số ngày tùy chọn trong một lần thêm. */
    public static final int MAX_DATES = 31;

    public static final Set<Integer> WORKDAYS = set(1, 2, 3, 4, 5);
    public static final Set<Integer> WEEKEND = set(6, 7);
    public static final Set<Integer> EVERY_DAY = set(1, 2, 3, 4, 5, 6, 7);

    private static final String[] NAMES = {
            "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy", "Chủ nhật"
    };
    private static final String[] SHORT = {"T2", "T3", "T4", "T5", "T6", "T7", "CN"};

    private GoalSchedule() {
        throw new AssertionError("No instance for GoalSchedule");
    }

    /** Cách lặp người dùng chọn trong form. */
    public enum Mode {
        /** Một ngày duy nhất (mặc định là hôm nay). */
        ONCE,
        /** Lặp hằng tuần vào các thứ đã chọn (bỏ các thứ không chọn). */
        WEEKDAYS,
        /** Nhiều ngày cụ thể chọn tay trên lịch. */
        DATES
    }

    /** Một mục tiêu cần tạo: hoặc theo ngày, hoặc theo thứ. */
    public static final class Slot {
        @Nullable
        private final LocalDate date;
        @Nullable
        private final Integer weekday;

        private Slot(@Nullable LocalDate date, @Nullable Integer weekday) {
            this.date = date;
            this.weekday = weekday;
        }

        public boolean isWeekly() {
            return weekday != null;
        }

        @Nullable
        public LocalDate getDate() {
            return date;
        }

        @Nullable
        public Integer getWeekday() {
            return weekday;
        }
    }

    /** Kết quả kiểm tra lịch: danh sách mục tiêu cần tạo hoặc thông báo lỗi. */
    public static final class Plan {
        private final List<Slot> slots;
        @Nullable
        private final String error;

        private Plan(List<Slot> slots, @Nullable String error) {
            this.slots = slots;
            this.error = error;
        }

        public boolean isOk() {
            return error == null;
        }

        @Nullable
        public String getError() {
            return error;
        }

        @NonNull
        public List<Slot> getSlots() {
            return slots;
        }
    }

    @NonNull
    public static Plan plan(
            @NonNull Mode mode,
            @NonNull LocalDate date,
            @NonNull Set<Integer> weekdays,
            @NonNull Set<LocalDate> dates,
            @NonNull LocalDate today
    ) {
        switch (mode) {
            case WEEKDAYS:
                return planWeekdays(weekdays);
            case DATES:
                return planDates(dates, today);
            case ONCE:
            default:
                String err = checkDate(date, today);
                return err != null
                        ? error(err)
                        : new Plan(Collections.singletonList(new Slot(date, null)), null);
        }
    }

    @NonNull
    private static Plan planWeekdays(@NonNull Set<Integer> weekdays) {
        if (weekdays.isEmpty()) {
            return error("Chọn ít nhất một thứ trong tuần");
        }
        List<Slot> slots = new ArrayList<>();
        for (int day : new TreeSet<>(weekdays)) {
            if (day < 1 || day > 7) {
                return error("Thứ phải từ Thứ Hai đến Chủ nhật");
            }
            slots.add(new Slot(null, day));
        }
        return new Plan(slots, null);
    }

    @NonNull
    private static Plan planDates(@NonNull Set<LocalDate> dates, @NonNull LocalDate today) {
        if (dates.isEmpty()) {
            return error("Chọn ít nhất một ngày");
        }
        if (dates.size() > MAX_DATES) {
            return error("Tối đa " + MAX_DATES + " ngày mỗi lần");
        }
        List<Slot> slots = new ArrayList<>();
        for (LocalDate d : new TreeSet<>(dates)) {
            String err = checkDate(d, today);
            if (err != null) {
                return error(err);
            }
            slots.add(new Slot(d, null));
        }
        return new Plan(slots, null);
    }

    @Nullable
    private static String checkDate(@NonNull LocalDate date, @NonNull LocalDate today) {
        if (date.isBefore(today)) {
            return "Không đặt mục tiêu cho ngày đã qua";
        }
        if (date.isAfter(today.plusDays(MAX_DAYS_AHEAD))) {
            return "Chỉ đặt mục tiêu trong vòng 1 năm tới";
        }
        return null;
    }

    @NonNull
    private static Plan error(@NonNull String message) {
        return new Plan(Collections.<Slot>emptyList(), message);
    }

    @NonNull
    public static String weekdayName(int weekday) {
        return NAMES[weekday - 1];
    }

    @NonNull
    public static String weekdayShort(int weekday) {
        return SHORT[weekday - 1];
    }

    @NonNull
    private static Set<Integer> set(@NonNull Integer... values) {
        return Collections.unmodifiableSet(new HashSet<>(Arrays.asList(values)));
    }

    /** Kết quả tạo nhiều mục tiêu cùng lúc: bao nhiêu mới, bao nhiêu đã có, lỗi đầu tiên (nếu có). */
    public static final class BatchResult {
        private final int created;
        private final int skipped;
        @Nullable
        private final String error;

        public BatchResult(int created, int skipped, @Nullable String error) {
            this.created = created;
            this.skipped = skipped;
            this.error = error;
        }

        public int getCreated() {
            return created;
        }

        public boolean isSuccess() {
            return error == null;
        }

        @NonNull
        public String summary() {
            if (error != null) {
                return created == 0
                        ? error
                        : String.format(Locale.ROOT, "Đã thêm %d mục tiêu, lỗi: %s", created, error);
            }
            if (created == 0) {
                return "Các mục tiêu này đã có sẵn";
            }
            if (skipped > 0) {
                return String.format(Locale.ROOT,
                        "Đã thêm %d mục tiêu, bỏ qua %d mục đã có", created, skipped);
            }
            return String.format(Locale.ROOT, "Đã thêm %d mục tiêu", created);
        }
    }
}
