package com.studyy.study.service;

import com.studyy.study.dto.StudySessionResponse;
import com.studyy.study.entity.StudySession;
import com.studyy.study.entity.StudySessionSegment;
import com.studyy.study.enums.StudyActivityType;
import com.studyy.study.enums.StudyClosedReason;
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
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test tich hop cho {@link StudySessionService} tren H2 (schema "study").
 *
 * <p>Chay trong mot transaction va rollback sau moi test, nen khong can
 * don DB.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class StudySessionServiceTest {

    @Autowired
    private StudySessionService service;

    @Autowired
    private StudySessionRepository sessionRepository;

    @Autowired
    private StudySessionSegmentRepository segmentRepository;

    private static final Long USER_ID = 1001L;

    @BeforeEach
    void cleanUp() {

        segmentRepository.deleteAll();
        sessionRepository.deleteAll();
    }

    // ==================================================================
    // start
    // ==================================================================

    @Test
    @DisplayName("start FLASHCARD -> STUDYING, co 1 segment mo, 0 giay")
    void startCreatesStudyingSessionWithOpenSegment() {

        StudySessionResponse response =
                service.startSession(USER_ID, StudyActivityType.FLASHCARD);

        assertNotNull(response.sessionId());
        assertEquals(StudySessionStatus.STUDYING, response.status());
        assertEquals(StudyActivityType.FLASHCARD, response.activityType());
        assertNotNull(response.currentSegmentStartedAt());
        assertNotNull(response.serverTime());
        assertEquals(0L, response.totalActiveSeconds());
        assertNull(response.closedReason());

        assertTrue(service.findOpenSegment(response.sessionId()).isPresent());
    }

    @Test
    @DisplayName("start OUTSIDE_STUDY -> WAITING, chua co segment")
    void startOutsideStudyWaitsWithoutSegment() {

        StudySessionResponse response =
                service.startSession(USER_ID, StudyActivityType.OUTSIDE_STUDY);

        assertEquals(StudySessionStatus.WAITING, response.status());
        assertEquals(0L, response.totalActiveSeconds());
        assertNull(response.currentSegmentStartedAt());
        assertTrue(service.findOpenSegment(response.sessionId()).isEmpty());
    }

    @Test
    @DisplayName("start lan 2 tra lai phien dang co, khong tao phien moi")
    void startTwiceReturnsSameSession() {

        StudySessionResponse first =
                service.startSession(USER_ID, StudyActivityType.FLASHCARD);

        StudySessionResponse second =
                service.startSession(USER_ID, StudyActivityType.FLASHCARD);

        assertEquals(first.sessionId(), second.sessionId());
        assertEquals(1L, sessionRepository.count());
    }

    // ==================================================================
    // heartbeat
    // ==================================================================

    @Test
    @DisplayName("heartbeat cap nhat lastHeartbeatAt va tra tong thoi gian")
    void heartbeatUpdatesTimestamp() {

        StudySessionResponse started =
                service.startSession(USER_ID, StudyActivityType.FLASHCARD);

        // Segment bat dau 90s truoc; heartbeat duoc cap nhat lai moi.
        backdateSegmentAndHeartbeat(
                started.sessionId(),
                Instant.now().minusSeconds(90)
        );

        StudySessionResponse response =
                service.heartbeat(started.sessionId(), USER_ID);

        assertNotNull(response.lastHeartbeatAt());
        assertTrue(response.currentSegmentSeconds() >= 90L);

        // total da bao gom segment dang mo
        assertTrue(response.totalActiveSeconds() >= 90L);
    }

    @Test
    @DisplayName("heartbeat cho phien da ket thuc: tra trang thai, khong loi")
    void heartbeatOnCompletedSessionIsIdempotent() {

        StudySessionResponse started =
                service.startSession(USER_ID, StudyActivityType.FLASHCARD);

        service.endSession(started.sessionId(), USER_ID);

        StudySessionResponse response =
                service.heartbeat(started.sessionId(), USER_ID);

        assertEquals(StudySessionStatus.COMPLETED, response.status());
    }

    @Test
    @DisplayName("heartbeatActive khong co phien -> empty")
    void heartbeatActiveReturnsEmptyWhenNoSession() {

        assertTrue(service.heartbeatActive(USER_ID).isEmpty());
    }

    // ==================================================================
    // end
    // ==================================================================

    @Test
    @DisplayName("end dong segment, chot total, ghi closedReason=MANUAL")
    void endClosesSegmentAndReconcilesTotal() {

        StudySessionResponse started =
                service.startSession(USER_ID, StudyActivityType.FLASHCARD);

        backdateSegmentAndHeartbeat(
                started.sessionId(),
                Instant.now().minusSeconds(600)
        );

        StudySessionResponse response =
                service.endSession(started.sessionId(), USER_ID);

        assertEquals(StudySessionStatus.COMPLETED, response.status());
        assertEquals(StudyClosedReason.MANUAL, response.closedReason());
        assertNotNull(response.endedAt());
        assertEquals(0L, response.currentSegmentSeconds());
        assertTrue(response.totalActiveSeconds() >= 590L);

        // total trong DB phai bang tong segment (doi soat)
        StudySession stored = sessionRepository.findById(started.sessionId())
                .orElseThrow();

        assertEquals(
                stored.getTotalActiveSeconds(),
                sessionRepository.sumClosedSegmentSeconds(stored.getId())
        );

        StudySessionSegment segment = segmentRepository.findAll().get(0);
        assertNotNull(segment.getEndedAt());
        assertNotNull(segment.getDurationSeconds());
        assertEquals("MANUAL", segment.getCloseReason());
    }

    @Test
    @DisplayName("end hai lan: lan 2 tra lai trang thai, khong 409, khong doi so")
    void endTwiceIsIdempotent() {

        StudySessionResponse started =
                service.startSession(USER_ID, StudyActivityType.FLASHCARD);

        StudySessionResponse first =
                service.endSession(started.sessionId(), USER_ID);

        StudySessionResponse second =
                service.endSession(started.sessionId(), USER_ID);

        assertEquals(first.totalActiveSeconds(), second.totalActiveSeconds());
        assertEquals(first.endedAt(), second.endedAt());
    }

    @Test
    @DisplayName("end phien cua user khac -> 404 (StudySessionNotFoundException)")
    void endOtherUsersSessionThrowsNotFound() {

        StudySessionResponse started =
                service.startSession(USER_ID, StudyActivityType.FLASHCARD);

        assertThrows(
                StudySessionNotFoundException.class,
                () -> service.endSession(started.sessionId(), 9999L)
        );
    }

    @Test
    @DisplayName("end phien WAITING (hoc ngoai app chua face-down) -> COMPLETED, 0 giay")
    void endWaitingSessionCompletesWithZeroSeconds() {

        StudySessionResponse started =
                service.startSession(USER_ID, StudyActivityType.OUTSIDE_STUDY);

        StudySessionResponse response =
                service.endSession(started.sessionId(), USER_ID);

        assertEquals(StudySessionStatus.COMPLETED, response.status());
        assertEquals(0L, response.totalActiveSeconds());
    }

    // ==================================================================
    // active
    // ==================================================================

    @Test
    @DisplayName("findActiveSession khong co phien -> empty (khong nem loi)")
    void findActiveReturnsEmptyWhenNoSession() {

        assertTrue(service.findActiveSession(USER_ID).isEmpty());
    }

    @Test
    @DisplayName("findActiveSession tu dong dong phien treo va tra COMPLETED")
    void findActiveClosesStaleSession() {

        StudySessionResponse started =
                service.startSession(USER_ID, StudyActivityType.FLASHCARD);

        // Heartbeat cu 1 gio -> qua timeout 120s
        backdateSession(started.sessionId(), Instant.now().minusSeconds(3600));

        Optional<StudySessionResponse> found =
                service.findActiveSession(USER_ID);

        assertTrue(found.isPresent());
        assertEquals(StudySessionStatus.COMPLETED, found.get().status());
        assertEquals(StudyClosedReason.STALE, found.get().closedReason());
    }

    // ==================================================================
    // stale / reap
    // ==================================================================

    @Test
    @DisplayName("Phien moi khong bi coi la treo")
    void freshSessionIsNotStale() {

        StudySessionResponse started =
                service.startSession(USER_ID, StudyActivityType.FLASHCARD);

        StudySession session = sessionRepository
                .findById(started.sessionId())
                .orElseThrow();

        assertFalse(service.isStale(session, Instant.now()));
    }

    @Test
    @DisplayName("reapStaleSessions dong phien treo va khong dung phien moi")
    void reapClosesOnlyStaleSessions() {

        StudySessionResponse stale =
                service.startSession(USER_ID, StudyActivityType.FLASHCARD);

        // Da hoc 2 gio, heartbeat cuoi 1 gio truoc (app bi kill 1 gio truoc).
        backdateSessionState(
                stale.sessionId(),
                Instant.now().minusSeconds(7200),
                Instant.now().minusSeconds(3600)
        );

        StudySessionResponse fresh =
                service.startSession(2002L, StudyActivityType.FLASHCARD);

        int closed = service.reapStaleSessions();

        assertEquals(1, closed);

        StudySession staleStored = sessionRepository
                .findById(stale.sessionId())
                .orElseThrow();

        assertEquals(StudySessionStatus.COMPLETED, staleStored.getStatus());
        assertEquals(StudyClosedReason.STALE, staleStored.getClosedReason());

        // Thoi gian bi chan boi heartbeat + grace: 3600 + 60s, khong phai 2 gio
        assertTrue(
                staleStored.getTotalActiveSeconds() <= 3670L,
                "total=" + staleStored.getTotalActiveSeconds()
        );
        assertTrue(
                staleStored.getTotalActiveSeconds() >= 3590L,
                "total=" + staleStored.getTotalActiveSeconds()
        );

        StudySession freshStored = sessionRepository
                .findById(fresh.sessionId())
                .orElseThrow();

        assertEquals(StudySessionStatus.STUDYING, freshStored.getStatus());
    }

    @Test
    @DisplayName("reap chay lai: khong dong lai phien da dong")
    void reapIsIdempotent() {

        StudySessionResponse stale =
                service.startSession(USER_ID, StudyActivityType.FLASHCARD);

        backdateSession(stale.sessionId(), Instant.now().minusSeconds(7200));

        assertEquals(1, service.reapStaleSessions());
        assertEquals(0, service.reapStaleSessions());
    }

    @Test
    @DisplayName("start sau khi phien cu treo: dong phien cu, mo phien moi")
    void startAfterStaleClosesOldSession() {

        StudySessionResponse stale =
                service.startSession(USER_ID, StudyActivityType.FLASHCARD);

        backdateSession(stale.sessionId(), Instant.now().minusSeconds(7200));

        StudySessionResponse fresh =
                service.startSession(USER_ID, StudyActivityType.FLASHCARD);

        assertNotEquals(stale.sessionId(), fresh.sessionId());

        StudySession staleStored = sessionRepository
                .findById(stale.sessionId())
                .orElseThrow();

        assertEquals(StudySessionStatus.COMPLETED, staleStored.getStatus());
        assertEquals(StudySessionStatus.STUDYING, sessionRepository
                .findById(fresh.sessionId())
                .orElseThrow()
                .getStatus());
    }

    // ==================================================================
    // logout
    // ==================================================================

    @Test
    @DisplayName("logout dong phien voi reason=LOGOUT, khong phai 404")
    void logoutClosesActiveSession() {

        StudySessionResponse started =
                service.startSession(USER_ID, StudyActivityType.FLASHCARD);

        service.endActiveSessionForLogout(USER_ID);

        StudySession stored = sessionRepository
                .findById(started.sessionId())
                .orElseThrow();

        assertEquals(StudySessionStatus.COMPLETED, stored.getStatus());
        assertEquals(StudyClosedReason.LOGOUT, stored.getClosedReason());
    }

    @Test
    @DisplayName("logout khi khong co phien: khong lam gi, khong loi")
    void logoutWithoutActiveSessionDoesNothing() {

        assertDoesNotThrow(
                () -> service.endActiveSessionForLogout(USER_ID)
        );

        assertEquals(0L, sessionRepository.count());
    }

    // ==================================================================
    // helper
    // ==================================================================

    /**
     * Day lui {@code last_heartbeat_at} cua phien (mo phong app bi kill).
     */
    private void backdateSession(Long sessionId, Instant heartbeat) {

        StudySession session = sessionRepository.findById(sessionId)
                .orElseThrow();

        session.setLastHeartbeatAt(heartbeat);
        sessionRepository.saveAndFlush(session);
    }

    /**
     * Mo phong mot phien da hoc tu {@code startedAt} va heartbeat lan cuoi
     * luc {@code heartbeatAt} (vd: app bi kill).
     */
    private void backdateSessionState(
            Long sessionId,
            Instant startedAt,
            Instant heartbeatAt
    ) {

        StudySession session = sessionRepository.findById(sessionId)
                .orElseThrow();

        session.setLastHeartbeatAt(heartbeatAt);
        sessionRepository.saveAndFlush(session);

        for (StudySessionSegment segment : segmentRepository.findAll()) {
            if (segment.getSession().getId().equals(sessionId)
                    && segment.getEndedAt() == null) {
                segment.setStartedAt(startedAt);
                segmentRepository.saveAndFlush(segment);
            }
        }
    }

    /**
     * Day lui ca segment dang mo lan heartbeat (mo phong da hoc 10 phut).
     */
    private void backdateSegmentAndHeartbeat(
            Long sessionId,
            Instant startedAt
    ) {

        StudySession session = sessionRepository.findById(sessionId)
                .orElseThrow();

        session.setLastHeartbeatAt(Instant.now());
        sessionRepository.saveAndFlush(session);

        List<StudySessionSegment> segments = segmentRepository.findAll();

        for (StudySessionSegment segment : segments) {
            if (segment.getSession().getId().equals(sessionId)) {
                segment.setStartedAt(startedAt);
                segmentRepository.saveAndFlush(segment);
            }
        }
    }
}
