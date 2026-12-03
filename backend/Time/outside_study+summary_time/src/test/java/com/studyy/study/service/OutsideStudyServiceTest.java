package com.studyy.study.service;

import com.studyy.study.dto.StudySessionResponse;
import com.studyy.study.entity.StudySession;
import com.studyy.study.entity.StudySessionSegment;
import com.studyy.study.enums.StudyActivityType;
import com.studyy.study.enums.StudySessionStatus;
import com.studyy.study.exception.StudySessionNotFoundException;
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

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class OutsideStudyServiceTest {

    @Autowired
    private OutsideStudyService outsideStudyService;

    @Autowired
    private StudySessionService studySessionService;

    @Autowired
    private StudySessionRepository sessionRepository;

    @Autowired
    private StudySessionSegmentRepository segmentRepository;

    private static final Long USER_ID = 3003L;

    @BeforeEach
    void cleanUp() {

        segmentRepository.deleteAll();
        sessionRepository.deleteAll();
    }

    @Test
    @DisplayName("face-down chuyen WAITING -> STUDYING va mo segment")
    void faceDownOpensSegment() {

        StudySessionResponse started =
                outsideStudyService.startOutsideStudy(USER_ID);

        assertEquals(StudySessionStatus.WAITING, started.status());

        StudySessionResponse response =
                outsideStudyService.faceDown(started.sessionId(), USER_ID);

        assertEquals(StudySessionStatus.STUDYING, response.status());
        assertNotNull(response.currentSegmentStartedAt());
        assertTrue(studySessionService
                .findOpenSegment(started.sessionId())
                .isPresent());
    }

    @Test
    @DisplayName("pick-up dong segment, total duoc doi soat tu segment")
    void pickUpClosesSegmentAndReconcilesTotal() {

        StudySessionResponse started =
                outsideStudyService.startOutsideStudy(USER_ID);

        outsideStudyService.faceDown(started.sessionId(), USER_ID);

        backdate(started.sessionId(), Instant.now().minusSeconds(300));

        StudySessionResponse paused =
                outsideStudyService.pickUp(started.sessionId(), USER_ID);

        assertEquals(StudySessionStatus.PAUSED, paused.status());
        assertNull(paused.currentSegmentStartedAt());
        assertEquals(0L, paused.currentSegmentSeconds());
        assertTrue(paused.totalActiveSeconds() >= 290L);

        StudySession stored = sessionRepository.findById(started.sessionId())
                .orElseThrow();

        assertEquals(
                stored.getTotalActiveSeconds(),
                sessionRepository.sumClosedSegmentSeconds(stored.getId())
        );
    }

    @Test
    @DisplayName("pause/resume nhieu lan: tong thoi gian cong don dung")
    void multiplePauseResumeAccumulates() {

        StudySessionResponse session =
                outsideStudyService.startOutsideStudy(USER_ID);

        Long id = session.sessionId();

        long expected = 0L;

        for (int i = 0; i < 3; i++) {

            outsideStudyService.faceDown(id, USER_ID);

            backdate(id, Instant.now().minusSeconds(100));

            StudySessionResponse paused =
                    outsideStudyService.pickUp(id, USER_ID);

            assertTrue(paused.totalActiveSeconds() >= expected + 90L);

            expected = paused.totalActiveSeconds();
        }

        assertTrue(expected >= 270L);

        // 3 segment da dong
        assertEquals(3L, segmentRepository.findAll().size());
    }

    @Test
    @DisplayName("pick-up khi dang PAUSED: idempotent, khong tao segment moi")
    void pickUpTwiceIsIdempotent() {

        StudySessionResponse started =
                outsideStudyService.startOutsideStudy(USER_ID);

        outsideStudyService.faceDown(started.sessionId(), USER_ID);

        StudySessionResponse first =
                outsideStudyService.pickUp(started.sessionId(), USER_ID);

        StudySessionResponse second =
                outsideStudyService.pickUp(started.sessionId(), USER_ID);

        assertEquals(first.totalActiveSeconds(), second.totalActiveSeconds());
        assertEquals(1L, segmentRepository.findAll().size());
    }

    @Test
    @DisplayName("face-down khi dang STUDYING: idempotent")
    void faceDownTwiceIsIdempotent() {

        StudySessionResponse started =
                outsideStudyService.startOutsideStudy(USER_ID);

        outsideStudyService.faceDown(started.sessionId(), USER_ID);

        assertDoesNotThrow(
                () -> outsideStudyService.faceDown(started.sessionId(), USER_ID)
        );

        assertEquals(1L, segmentRepository.findAll().size());
    }

    @Test
    @DisplayName("pick-up khi chua face-down: 409 (IllegalStateException)")
    void pickUpWithoutFaceDownFails() {

        StudySessionResponse started =
                outsideStudyService.startOutsideStudy(USER_ID);

        assertThrows(
                IllegalStateException.class,
                () -> outsideStudyService.pickUp(started.sessionId(), USER_ID)
        );
    }

    @Test
    @DisplayName("face-down tren phien khong ton tai: 404")
    void faceDownOnMissingSessionThrowsNotFound() {

        assertThrows(
                StudySessionNotFoundException.class,
                () -> outsideStudyService.faceDown(999_999L, USER_ID)
        );
    }

    @Test
    @DisplayName("getActiveOutsideStudy: null khi khong co phien")
    void activeOutsideStudyReturnsNullWhenNone() {

        assertNull(outsideStudyService.getActiveOutsideStudy(USER_ID));
    }

    @Test
    @DisplayName("getActiveOutsideStudy: tra phien OUTSIDE_STUDY dang mo")
    void activeOutsideStudyReturnsSession() {

        outsideStudyService.startOutsideStudy(USER_ID);

        StudySessionResponse active =
                outsideStudyService.getActiveOutsideStudy(USER_ID);

        assertNotNull(active);
        assertEquals(StudyActivityType.OUTSIDE_STUDY, active.activityType());
    }

    @Test
    @DisplayName("endOutsideStudy dong phien dang PAUSED, giu nguyen thoi gian")
    void endOutsideStudyKeepsAccumulatedTime() {

        StudySessionResponse started =
                outsideStudyService.startOutsideStudy(USER_ID);

        outsideStudyService.faceDown(started.sessionId(), USER_ID);
        backdate(started.sessionId(), Instant.now().minusSeconds(200));

        StudySessionResponse paused =
                outsideStudyService.pickUp(started.sessionId(), USER_ID);

        StudySessionResponse ended =
                outsideStudyService.endOutsideStudy(started.sessionId(), USER_ID);

        assertEquals(StudySessionStatus.COMPLETED, ended.status());
        assertEquals(paused.totalActiveSeconds(), ended.totalActiveSeconds());
        assertTrue(ended.totalActiveSeconds() >= 190L);
    }

    /**
     * Day lui moc bat dau segment dang mo va heartbeat (mo phong da hoc lau).
     */
    private void backdate(Long sessionId, Instant startedAt) {

        StudySession session = sessionRepository.findById(sessionId)
                .orElseThrow();

        // Heartbeat moi => khong bi coi la treo, thoi gian khong bi cat.
        session.setLastHeartbeatAt(Instant.now());
        sessionRepository.saveAndFlush(session);

        for (StudySessionSegment segment : segmentRepository.findAll()) {
            if (segment.getSession().getId().equals(sessionId)
                    && segment.getEndedAt() == null) {
                segment.setStartedAt(startedAt);
                segmentRepository.saveAndFlush(segment);
            }
        }
    }
}
