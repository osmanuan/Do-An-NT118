package com.studyy.study.service;

import com.studyy.study.dto.StudyGoalRequest;
import com.studyy.study.dto.StudyGoalResponse;
import com.studyy.study.dto.StudyGoalWeekDay;
import com.studyy.study.dto.UpdateStudyGoalRequest;
import com.studyy.study.entity.StudySession;
import com.studyy.study.enums.GoalScope;
import com.studyy.study.enums.StudyActivityType;
import com.studyy.study.enums.StudySessionStatus;
import com.studyy.study.exception.StudyGoalNotFoundException;
import com.studyy.study.repository.StudyGoalRepository;
import com.studyy.study.repository.StudySessionRepository;
import com.studyy.study.repository.StudySessionSegmentRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class StudyGoalServiceTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final Long USER_ID = 5001L;
    private static final Long OTHER_USER_ID = 5002L;

    @Autowired
    private StudyGoalService service;

    @Autowired
    private StudyGoalRepository goalRepository;

    @Autowired
    private StudySessionRepository sessionRepository;

    @Autowired
    private StudySessionSegmentRepository segmentRepository;

    private LocalDate today;

    @BeforeEach
    void cleanUp() {

        segmentRepository.deleteAll();
        sessionRepository.deleteAll();
        goalRepository.deleteAll();

        today = LocalDate.now(ZONE);
    }

    private static StudyGoalRequest daily(
            LocalDate date,
            StudyActivityType type,
            long seconds
    ) {
        return new StudyGoalRequest(
                GoalScope.DAILY, date, null, type, seconds, 0, false
        );
    }

    private static StudyGoalRequest weekly(
            int weekday,
            StudyActivityType type,
            long seconds
    ) {
        return new StudyGoalRequest(
                GoalScope.WEEKLY, null, weekday, type, seconds, 0, false
        );
    }

    private void completedSession(
            Long userId,
            StudyActivityType type,
            LocalDate day,
            int hourOfDay,
            long seconds,
            StudySessionStatus status
    ) {
        StudySession session = new StudySession();
        session.setUserId(userId);
        session.setActivityType(type);
        session.setStatus(status);
        Instant start = day.atTime(hourOfDay, 0).atZone(ZONE).toInstant();
        session.setStartedAt(start);
        session.setEndedAt(start.plusSeconds(seconds));
        session.setTotalActiveSeconds(seconds);
        sessionRepository.save(session);
    }

    // ==================================================================
    // tao
    // ==================================================================

    @Test
    @DisplayName("tao muc tieu DAILY cho ngay mai")
    void createDailyForTomorrow() {

        StudyGoalResponse response = service.create(
                USER_ID,
                daily(today.plusDays(1), StudyActivityType.OUTSIDE_STUDY, 7200),
                ZONE
        );

        assertNotNull(response.id());
        assertEquals(GoalScope.DAILY, response.scope());
        assertEquals(today.plusDays(1), response.goalDate());
        assertNull(response.weekday());
        assertEquals(7200L, response.targetSeconds());
        assertEquals(0L, response.progressSeconds());
    }

    @Test
    @DisplayName("hom nay van duoc tao muc tieu")
    void createDailyForTodayIsAllowed() {

        assertDoesNotThrow(() -> service.create(
                USER_ID,
                daily(today, StudyActivityType.FLASHCARD, 3600),
                ZONE
        ));
    }

    @Test
    @DisplayName("ngay qua khu bi tu choi")
    void createDailyInPastIsRejected() {

        assertThrows(IllegalArgumentException.class, () -> service.create(
                USER_ID,
                daily(today.minusDays(1), StudyActivityType.FLASHCARD, 3600),
                ZONE
        ));
    }

    @Test
    @DisplayName("DAILY thieu ngay hoac co weekday bi tu choi")
    void dailyRequiresDateOnly() {

        assertThrows(IllegalArgumentException.class, () -> service.create(
                USER_ID,
                new StudyGoalRequest(GoalScope.DAILY, null, null,
                        StudyActivityType.TEST, 60L, 0, false),
                ZONE
        ));

        assertThrows(IllegalArgumentException.class, () -> service.create(
                USER_ID,
                new StudyGoalRequest(GoalScope.DAILY, today, 3,
                        StudyActivityType.TEST, 60L, 0, false),
                ZONE
        ));
    }

    @Test
    @DisplayName("WEEKLY phai co weekday 1..7 va khong co ngay")
    void weeklyRequiresWeekdayInRange() {

        assertThrows(IllegalArgumentException.class, () -> service.create(
                USER_ID,
                weekly(0, StudyActivityType.TEST, 60),
                ZONE
        ));

        assertThrows(IllegalArgumentException.class, () -> service.create(
                USER_ID,
                weekly(8, StudyActivityType.TEST, 60),
                ZONE
        ));

        assertThrows(IllegalArgumentException.class, () -> service.create(
                USER_ID,
                new StudyGoalRequest(GoalScope.WEEKLY, today, 2,
                        StudyActivityType.TEST, 60L, 0, false),
                ZONE
        ));

        assertDoesNotThrow(() -> service.create(
                USER_ID,
                weekly(7, StudyActivityType.TEST, 60),
                ZONE
        ));
    }

    @Test
    @DisplayName("GROUP_STUDY khong dat muc tieu duoc")
    void groupStudyIsRejected() {

        assertThrows(IllegalArgumentException.class, () -> service.create(
                USER_ID,
                daily(today, StudyActivityType.GROUP_STUDY, 60),
                ZONE
        ));
    }

    @Test
    @DisplayName("muc tieu am bi tu choi")
    void negativeTargetIsRejected() {

        assertThrows(IllegalArgumentException.class, () -> service.create(
                USER_ID,
                daily(today, StudyActivityType.TEST, -1),
                ZONE
        ));
    }

    @Test
    @DisplayName("trung (user, ngay, loai) -> IllegalStateException")
    void duplicateDailyGoalConflicts() {

        service.create(USER_ID,
                daily(today.plusDays(2), StudyActivityType.FLASHCARD, 60), ZONE);

        assertThrows(IllegalStateException.class, () -> service.create(
                USER_ID,
                daily(today.plusDays(2), StudyActivityType.FLASHCARD, 120),
                ZONE
        ));

        // Khac loai hoac khac user thi duoc.
        assertDoesNotThrow(() -> service.create(USER_ID,
                daily(today.plusDays(2), StudyActivityType.TEST, 120), ZONE));
        assertDoesNotThrow(() -> service.create(OTHER_USER_ID,
                daily(today.plusDays(2), StudyActivityType.FLASHCARD, 120), ZONE));
    }

    @Test
    @DisplayName("trung (user, thu, loai) WEEKLY -> IllegalStateException")
    void duplicateWeeklyGoalConflicts() {

        service.create(USER_ID, weekly(2, StudyActivityType.TEST, 60), ZONE);

        assertThrows(IllegalStateException.class, () -> service.create(
                USER_ID, weekly(2, StudyActivityType.TEST, 90), ZONE));
    }

    // ==================================================================
    // doc theo ngay
    // ==================================================================

    @Test
    @DisplayName("WEEKLY ap dung vao dung thu")
    void weeklyAppliesOnMatchingWeekday() {

        LocalDate day = today.plusDays(3);

        service.create(USER_ID,
                weekly(day.getDayOfWeek().getValue(), StudyActivityType.TEST, 1800),
                ZONE);

        assertEquals(1, service.getForDate(USER_ID, day, ZONE).size());
        assertTrue(service.getForDate(USER_ID, day.plusDays(1), ZONE).isEmpty());
        assertEquals(1, service.getForDate(USER_ID, day.plusDays(7), ZONE).size());
    }

    @Test
    @DisplayName("DAILY ghi de WEEKLY cung loai, khac loai van hien")
    void dailyOverridesWeeklyOfSameType() {

        LocalDate day = today.plusDays(4);
        int weekday = day.getDayOfWeek().getValue();

        service.create(USER_ID,
                weekly(weekday, StudyActivityType.OUTSIDE_STUDY, 3600), ZONE);
        service.create(USER_ID,
                weekly(weekday, StudyActivityType.TEST, 900), ZONE);
        service.create(USER_ID,
                daily(day, StudyActivityType.OUTSIDE_STUDY, 7200), ZONE);

        List<StudyGoalResponse> goals = service.getForDate(USER_ID, day, ZONE);

        assertEquals(2, goals.size());

        StudyGoalResponse outside = goals.stream()
                .filter(g -> g.goalType() == StudyActivityType.OUTSIDE_STUDY)
                .findFirst().orElseThrow();
        assertEquals(GoalScope.DAILY, outside.scope());
        assertEquals(7200L, outside.targetSeconds());

        StudyGoalResponse test = goals.stream()
                .filter(g -> g.goalType() == StudyActivityType.TEST)
                .findFirst().orElseThrow();
        assertEquals(GoalScope.WEEKLY, test.scope());
    }

    @Test
    @DisplayName("tien do cong cac phien COMPLETED cung loai trong ngay")
    void progressSumsCompletedSessionsOfSameTypeAndDay() {

        service.create(USER_ID,
                daily(today, StudyActivityType.FLASHCARD, 3600), ZONE);

        completedSession(USER_ID, StudyActivityType.FLASHCARD, today, 8, 600,
                StudySessionStatus.COMPLETED);
        completedSession(USER_ID, StudyActivityType.FLASHCARD, today, 20, 300,
                StudySessionStatus.COMPLETED);

        // Khong tinh: khac loai, khac ngay, khac user, chua COMPLETED.
        completedSession(USER_ID, StudyActivityType.TEST, today, 9, 999,
                StudySessionStatus.COMPLETED);
        completedSession(USER_ID, StudyActivityType.FLASHCARD, today.minusDays(1), 9, 999,
                StudySessionStatus.COMPLETED);
        completedSession(OTHER_USER_ID, StudyActivityType.FLASHCARD, today, 9, 999,
                StudySessionStatus.COMPLETED);
        completedSession(USER_ID, StudyActivityType.FLASHCARD, today, 10, 999,
                StudySessionStatus.CANCELLED);

        List<StudyGoalResponse> goals = service.getForDate(USER_ID, today, ZONE);

        assertEquals(1, goals.size());
        assertEquals(900L, goals.get(0).progressSeconds());
    }

    @Test
    @DisplayName("muc tieu cua user khac khong lo ra")
    void goalsAreIsolatedPerUser() {

        service.create(OTHER_USER_ID,
                daily(today, StudyActivityType.FLASHCARD, 60), ZONE);

        assertTrue(service.getForDate(USER_ID, today, ZONE).isEmpty());
    }

    // ==================================================================
    // sua / xoa
    // ==================================================================

    @Test
    @DisplayName("sua doi muc tieu va co lap lai")
    void updateChangesTargets() {

        StudyGoalResponse created = service.create(USER_ID,
                daily(today.plusDays(1), StudyActivityType.FLASHCARD, 60), ZONE);

        StudyGoalResponse updated = service.update(
                USER_ID,
                created.id(),
                new UpdateStudyGoalRequest(5400L, 12, true),
                ZONE
        );

        assertEquals(created.id(), updated.id());
        assertEquals(5400L, updated.targetSeconds());
        assertEquals(12, updated.targetCount());
        assertTrue(updated.repeatInDay());
    }

    @Test
    @DisplayName("sua muc tieu cua user khac -> khong tim thay")
    void updateOtherUsersGoalIsNotFound() {

        StudyGoalResponse created = service.create(OTHER_USER_ID,
                daily(today, StudyActivityType.FLASHCARD, 60), ZONE);

        assertThrows(StudyGoalNotFoundException.class, () -> service.update(
                USER_ID,
                created.id(),
                new UpdateStudyGoalRequest(1L, 0, false),
                ZONE
        ));
    }

    @Test
    @DisplayName("xoa muc tieu cua minh; cua nguoi khac -> khong tim thay")
    void deleteOnlyOwnGoal() {

        StudyGoalResponse mine = service.create(USER_ID,
                daily(today, StudyActivityType.FLASHCARD, 60), ZONE);
        StudyGoalResponse theirs = service.create(OTHER_USER_ID,
                daily(today, StudyActivityType.FLASHCARD, 60), ZONE);

        assertThrows(StudyGoalNotFoundException.class,
                () -> service.delete(USER_ID, theirs.id()));

        service.delete(USER_ID, mine.id());

        assertTrue(service.getForDate(USER_ID, today, ZONE).isEmpty());
        assertTrue(goalRepository.findById(theirs.id()).isPresent());
    }

    // ==================================================================
    // tuan
    // ==================================================================

    @Test
    @DisplayName("tom tat tuan: 7 ngay, danh dau ngay co muc tieu")
    void weekSummaryMarksDaysWithGoals() {

        LocalDate start = today.plusDays(1);

        service.create(USER_ID,
                daily(start.plusDays(2), StudyActivityType.FLASHCARD, 3600), ZONE);
        service.create(USER_ID,
                daily(start.plusDays(2), StudyActivityType.TEST, 1800), ZONE);
        service.create(USER_ID,
                weekly(start.plusDays(4).getDayOfWeek().getValue(),
                        StudyActivityType.OUTSIDE_STUDY, 600), ZONE);

        List<StudyGoalWeekDay> week = service.getWeek(USER_ID, start, ZONE);

        assertEquals(7, week.size());
        assertEquals(start, week.get(0).date());
        assertFalse(week.get(0).hasGoal());
        assertTrue(week.get(2).hasGoal());
        assertEquals(5400L, week.get(2).targetSeconds());
        assertTrue(week.get(4).hasGoal());
        assertEquals(600L, week.get(4).targetSeconds());
        assertFalse(week.get(5).hasGoal());
    }
}
