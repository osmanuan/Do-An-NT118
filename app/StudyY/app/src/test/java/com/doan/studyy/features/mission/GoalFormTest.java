package com.doan.studyy.features.mission;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.doan.studyy.data.model.StudyActivityType;
import com.doan.studyy.features.mission.data.GoalForm;

import org.junit.Test;

/** Luat nhap form Muc tieu: don vi mac dinh la phut, o chi nhan so, khop gioi han backend. */
public class GoalFormTest {

    @Test
    public void minutesAreConvertedToSeconds() {
        GoalForm.Result r = GoalForm.validate(StudyActivityType.OUTSIDE_STUDY, "90", "");
        assertTrue(r.isOk());
        assertEquals(5400L, r.getTargetSeconds());
        assertEquals(0, r.getTargetCount());
    }

    @Test
    public void selfStudyRequiresPositiveMinutes() {
        assertFalse(GoalForm.validate(StudyActivityType.OUTSIDE_STUDY, "", "").isOk());
        assertFalse(GoalForm.validate(StudyActivityType.OUTSIDE_STUDY, "0", "").isOk());
        assertNotNull(GoalForm.validate(StudyActivityType.OUTSIDE_STUDY, "0", "").getError());
    }

    @Test
    public void rejectsMoreThanOneDay() {
        assertTrue(GoalForm.validate(StudyActivityType.OUTSIDE_STUDY, "1440", "").isOk());
        assertFalse(GoalForm.validate(StudyActivityType.OUTSIDE_STUDY, "1441", "").isOk());
    }

    @Test
    public void rejectsNonDigitsAndHugeNumbers() {
        assertFalse(GoalForm.validate(StudyActivityType.OUTSIDE_STUDY, "1.5", "").isOk());
        assertFalse(GoalForm.validate(StudyActivityType.OUTSIDE_STUDY, "-3", "").isOk());
        assertFalse(GoalForm.validate(StudyActivityType.OUTSIDE_STUDY, "99999999999999", "").isOk());
    }

    @Test
    public void countIsOnlyUsedForFlashcardAndTest() {
        assertTrue(GoalForm.usesCount(StudyActivityType.FLASHCARD));
        assertTrue(GoalForm.usesCount(StudyActivityType.TEST));
        assertFalse(GoalForm.usesCount(StudyActivityType.OUTSIDE_STUDY));

        GoalForm.Result self = GoalForm.validate(StudyActivityType.OUTSIDE_STUDY, "30", "25");
        assertTrue(self.isOk());
        assertEquals("so luong bi bo qua voi tu hoc", 0, self.getTargetCount());
    }

    @Test
    public void flashcardAcceptsCountOnlyOrMinutesOnly() {
        GoalForm.Result countOnly = GoalForm.validate(StudyActivityType.FLASHCARD, "", "20");
        assertTrue(countOnly.isOk());
        assertEquals(0L, countOnly.getTargetSeconds());
        assertEquals(20, countOnly.getTargetCount());

        assertTrue(GoalForm.validate(StudyActivityType.TEST, "45", "").isOk());
        assertFalse("can it nhat mot muc tieu", GoalForm.validate(StudyActivityType.TEST, "", "").isOk());
        assertFalse(GoalForm.validate(StudyActivityType.TEST, "0", "0").isOk());
    }

    @Test
    public void rejectsCountAboveBackendLimit() {
        assertTrue(GoalForm.validate(StudyActivityType.FLASHCARD, "", "10000").isOk());
        assertFalse(GoalForm.validate(StudyActivityType.FLASHCARD, "", "10001").isOk());
    }

    @Test
    public void groupStudyIsNeverAllowed() {
        // Backend: "Khong dat muc tieu cho hoc nhom".
        assertFalse(GoalForm.validate(StudyActivityType.GROUP_STUDY, "30", "").isOk());
        assertNull(GoalForm.validate(StudyActivityType.FLASHCARD, "30", "").getError());
    }
}
