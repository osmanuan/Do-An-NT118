package com.doan.studyy.core.utils;

import androidx.annotation.NonNull;

import com.doan.studyy.data.model.StudyActivityType;
import com.doan.studyy.data.model.StudyGoal;

import java.util.Locale;

/** Chu hien thi cua muc tieu, dung chung cho Trang chu va man Muc tieu. */
public final class GoalLabels {

    private GoalLabels() {
        throw new AssertionError("No instance for GoalLabels");
    }

    @NonNull
    public static String typeName(@NonNull StudyActivityType type) {
        switch (type) {
            case FLASHCARD:
                return "Học Flashcard";
            case TEST:
                return "Luyện đề Test";
            case GROUP_STUDY:
                return "Học nhóm";
            case OUTSIDE_STUDY:
            default:
                return "Thời gian tự học";
        }
    }

    /** "2 giờ" khi tròn giờ, ngược lại "1 giờ 30 phút". */
    @NonNull
    public static String targetTime(long seconds) {
        if (seconds > 0L && seconds % 3600L == 0L) {
            return String.format(Locale.ROOT, "%d giờ", seconds / 3600L);
        }
        return DurationFormat.shortDuration(seconds);
    }

    /** "Học Flashcard: 10 phút / 30 phút (33%)". */
    @NonNull
    public static String describe(@NonNull StudyGoal goal) {
        return typeName(goal.getGoalType()) + ": "
                + DurationFormat.shortDuration(goal.getProgressSeconds())
                + " / " + DurationFormat.shortDuration(goal.getTargetSeconds())
                + " (" + goal.getProgressPercent() + "%)";
    }
}
