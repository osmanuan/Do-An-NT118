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

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Nghiep vu phien hoc: bat dau, tam dung, ket thuc, heartbeat.
 *
 * <p>Ba nguyen tac:
 * <ul>
 *   <li><b>Server la nguon su that ve thoi gian.</b> Server tra
 *       {@code totalActiveSeconds} DA gom segment dang mo va {@code serverTime}
 *       lam moc cho client, thay vi bat client tu cong bang dong ho dien thoai.</li>
 *   <li><b>Idempotent.</b> Goi ket thuc / tam dung hai lan tra 200 voi trang
 *       thai hien tai, khong tra 409. Mobile hay mat response roi retry.</li>
 *   <li><b>Chong phong gio.</b> Segment duoc dong tai
 *       {@code min(now, lastHeartbeat + grace)} de app bi kill khong tao ra
 *       hang chuc gio hoc ao.</li>
 * </ul>
 */
@Service
public class StudySessionService {

    private static final List<StudySessionStatus> ACTIVE_STATUSES = List.of(
            StudySessionStatus.WAITING,
            StudySessionStatus.STUDYING,
            StudySessionStatus.PAUSED
    );

    private final StudySessionRepository studySessionRepository;
    private final StudySessionSegmentRepository studySessionSegmentRepository;
    private final StudyTimePolicy timePolicy;

    public StudySessionService(
            StudySessionRepository studySessionRepository,
            StudySessionSegmentRepository studySessionSegmentRepository,
            StudyTimePolicy timePolicy
    ) {
        this.studySessionRepository = studySessionRepository;
        this.studySessionSegmentRepository = studySessionSegmentRepository;
        this.timePolicy = timePolicy;
    }

    // ==================================================================
    // Bat dau
    // ==================================================================

    @Transactional
    public StudySessionResponse startSession(
            Long userId,
            StudyActivityType activityType
    ) {

        // Don phien treo truoc, neu khong unique index se chan user.
        closeStaleSessionIfAny(userId);

        Optional<StudySession> existing = findActiveEntity(userId);

        if (existing.isPresent()) {
            // Tra ve phien dang co thay vi 409: bat dau khi da co phien la
            // thao tac trung lap tu client (double-tap, retry sau timeout).
            return toResponse(existing.get());
        }

        Instant now = Instant.now();

        StudySession session = new StudySession();

        session.setUserId(userId);
        session.setActivityType(activityType);
        session.setStartedAt(now);
        session.setTotalActiveSeconds(0L);
        session.setLastHeartbeatAt(now);

        if (activityType == StudyActivityType.OUTSIDE_STUDY) {
            // Hoc ngoai app: bat dau o trang thai "up mat dien thoai"
            // (WAITING) va chua tinh gio.
            session.setStatus(StudySessionStatus.WAITING);
        } else {
            session.setStatus(StudySessionStatus.STUDYING);
        }

        StudySession saved;

        try {
            saved = studySessionRepository.saveAndFlush(session);
        } catch (DataIntegrityViolationException ex) {
            // Hai request "start" chay song song: partial unique index
            // uq_study_sessions_one_active_per_user chan request den sau.
            // Doc lai phien vua duoc tao thay vi tra 500.
            return toResponse(findActiveEntity(userId).orElseThrow(() -> ex));
        }

        if (activityType != StudyActivityType.OUTSIDE_STUDY) {
            openSegment(saved, now);
        }

        return toResponse(saved, now);
    }

    // ==================================================================
    // Heartbeat
    // ==================================================================

    /**
     * Client bao "toi van dang hoc". Goi lai nhieu lan vo hai.
     *
     * <p>Neu phien da ket thuc, tra trang thai cuoi cung de client hien thi
     * dung thay vi bao loi.
     */
    @Transactional
    public StudySessionResponse heartbeat(Long sessionId, Long userId) {

        StudySession session = requireSession(sessionId, userId);

        if (!session.isActive()) {
            return toResponse(session);
        }

        Instant now = Instant.now();

        session.setLastHeartbeatAt(now);

        // Heartbeat cung la dip tot de dong segment da vuot tran.
        if (session.getStatus() == StudySessionStatus.STUDYING) {
            closeSegmentIfOverCeiling(session, now);
        }

        StudySession saved = studySessionRepository.save(session);

        return toResponse(saved, now);
    }

    /** Heartbeat cho phien dang hoat dong cua user (client khong nho id). */
    @Transactional
    public Optional<StudySessionResponse> heartbeatActive(Long userId) {

        Optional<StudySession> found = findActiveEntity(userId);

        if (found.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(heartbeat(found.get().getId(), userId));
    }

    // ==================================================================
    // Ket thuc
    // ==================================================================

    @Transactional
    public StudySessionResponse endSession(Long sessionId, Long userId) {

        StudySession session = requireSession(sessionId, userId);

        // Idempotent: da ket thuc roi thi tra lai trang thai, khong 409.
        if (!session.isActive()) {
            return toResponse(session);
        }

        closeSession(session, StudyClosedReason.MANUAL);

        StudySession saved = studySessionRepository.save(session);

        return toResponse(saved);
    }

    // ==================================================================
    // Doc
    // ==================================================================

    /**
     * Phien dang hoat dong, hoac empty neu khong co.
     *
     * <p>Truoc day ham nay nem 400 khi khong co phien — sai semantics:
     * day la trang thai binh thuong, client poll dinh ky se nhan 400 lien
     * tuc. Gio tra Optional, controller doi thanh 204.
     */
    @Transactional
    public Optional<StudySessionResponse> findActiveSession(Long userId) {

        Optional<StudySession> found = findActiveEntity(userId);

        if (found.isEmpty()) {
            return Optional.empty();
        }

        StudySession session = found.get();

        // Neu phien da treo qua lau (app bi kill), dong luon truoc khi tra
        // de client thay trang thai COMPLETED va tong thoi gian da chot.
        if (isStale(session, Instant.now())) {

            closeSession(session, StudyClosedReason.STALE);
            session = studySessionRepository.save(session);
        }

        return Optional.of(toResponse(session));
    }

    // ==================================================================
    // Dong phien — dung chung cho MANUAL / LOGOUT / STALE
    // ==================================================================

    /**
     * Dong mot phien dang hoat dong.
     *
     * <p>Truoc day WAITING ket thuc thanh COMPLETED o duong {@code /end}
     * nhung lai thanh CANCELLED o duong logout — cung mot hanh dong nguoi
     * dung, hai ket qua. Gio dung mot duong duy nhat, va ghi lai duong nao
     * da dong trong {@code closedReason}.
     */
    @Transactional
    public void closeSession(StudySession session, StudyClosedReason reason) {

        if (!session.isActive()) {
            return;
        }

        Instant now = Instant.now();

        if (session.getStatus() == StudySessionStatus.STUDYING) {
            closeOpenSegment(session, now, reason);
        }

        session.setStatus(StudySessionStatus.COMPLETED);
        session.setEndedAt(now);
        session.setClosedReason(reason);

        // Doi soat: segment la nguon su that, total chi la cache.
        session.setTotalActiveSeconds(sumClosedSegments(session));
    }

    @Transactional
    public void endActiveSessionForLogout(Long userId) {

        Optional<StudySession> found = findActiveEntity(userId);

        if (found.isEmpty()) {
            return;
        }

        StudySession session = found.get();

        closeSession(session, StudyClosedReason.LOGOUT);

        studySessionRepository.save(session);
    }

    // ==================================================================
    // Quet phien treo
    // ==================================================================

    /**
     * Dong cac phien STUDYING khong con heartbeat.
     *
     * @return so phien da dong
     */
    @Transactional
    public int reapStaleSessions() {

        Instant now = Instant.now();

        List<StudySession> candidates =
                studySessionRepository.findByStatusIn(
                        List.of(StudySessionStatus.STUDYING)
                );

        int closed = 0;

        for (StudySession session : candidates) {

            if (!isStale(session, now)) {
                continue;
            }

            closeSession(session, StudyClosedReason.STALE);
            studySessionRepository.save(session);
            closed++;
        }

        return closed;
    }

    /** True neu phien STUDYING da qua thoi gian cho heartbeat. */
    public boolean isStale(StudySession session, Instant now) {

        if (session.getStatus() != StudySessionStatus.STUDYING) {
            return false;
        }

        Instant last = session.getLastHeartbeatAt();

        if (last == null) {

            // Client cu chua gui heartbeat: dung moc bat dau segment.
            last = studySessionSegmentRepository
                    .findFirstBySessionIdAndEndedAtIsNull(session.getId())
                    .map(StudySessionSegment::getStartedAt)
                    .orElse(session.getStartedAt());
        }

        return last.plus(timePolicy.getHeartbeatTimeout()).isBefore(now);
    }

    private void closeStaleSessionIfAny(Long userId) {

        Optional<StudySession> active = findActiveEntity(userId);

        if (active.isEmpty()) {
            return;
        }

        StudySession session = active.get();

        if (!isStale(session, Instant.now())) {
            return;
        }

        closeSession(session, StudyClosedReason.STALE);
        studySessionRepository.save(session);
    }

    // ==================================================================
    // Segment
    // ==================================================================

    /** Mo segment moi. Chi goi khi chac chan khong con segment mo. */
    @Transactional
    public StudySessionSegment openSegment(
            StudySession session,
            Instant startedAt
    ) {

        StudySessionSegment segment = new StudySessionSegment();
        segment.setSession(session);
        segment.setStartedAt(startedAt);

        return studySessionSegmentRepository.saveAndFlush(segment);
    }

    public Optional<StudySessionSegment> findOpenSegment(Long sessionId) {
        return studySessionSegmentRepository
                .findFirstBySessionIdAndEndedAtIsNull(sessionId);
    }

    /**
     * Dong segment dang mo tai moc hieu luc (khong vuot heartbeat cuoi).
     *
     * <p>Sau khi dong, cap nhat lai cache {@code total_active_seconds} cua
     * phien tu tat ca segment da dong.
     *
     * @return do dai da ghi nhan, 0 neu khong co segment mo
     */
    @Transactional
    public long closeOpenSegment(
            StudySession session,
            Instant now,
            StudyClosedReason reason
    ) {

        Optional<StudySessionSegment> open = findOpenSegment(session.getId());

        if (open.isEmpty()) {
            return 0L;
        }

        StudySessionSegment segment = open.get();

        Instant effectiveEnd = timePolicy.effectiveEnd(
                segment.getStartedAt(),
                session.getLastHeartbeatAt(),
                now
        );

        long seconds = timePolicy.secondsBetween(
                segment.getStartedAt(),
                effectiveEnd
        );

        segment.setEndedAt(effectiveEnd);
        segment.setDurationSeconds(seconds);
        segment.setCloseReason(reason.name());

        studySessionSegmentRepository.saveAndFlush(segment);

        session.setTotalActiveSeconds(sumClosedSegments(session));
        studySessionRepository.save(session);

        return seconds;
    }

    private void closeSegmentIfOverCeiling(StudySession session, Instant now) {

        Optional<StudySessionSegment> open = findOpenSegment(session.getId());

        if (open.isEmpty()) {
            return;
        }

        StudySessionSegment segment = open.get();

        Instant ceiling = segment.getStartedAt()
                .plus(timePolicy.maxSegmentDuration());

        if (!now.isAfter(ceiling)) {
            return;
        }

        segment.setEndedAt(ceiling);
        segment.setDurationSeconds(
                timePolicy.secondsBetween(segment.getStartedAt(), ceiling)
        );
        segment.setCloseReason(StudyClosedReason.STALE.name());

        studySessionSegmentRepository.saveAndFlush(segment);

        // Phai cap nhat ca cache, neu khong doan vua dong bi mat khoi tong.
        session.setTotalActiveSeconds(sumClosedSegments(session));
    }

    // ==================================================================
    // Helper
    // ==================================================================

    public StudySession save(StudySession session) {
        return studySessionRepository.save(session);
    }

    public Optional<StudySession> findActiveEntity(Long userId) {
        return studySessionRepository.findFirstByUserIdAndStatusIn(
                userId,
                ACTIVE_STATUSES
        );
    }

    public StudySession requireSession(Long sessionId, Long userId) {

        return studySessionRepository
                .findByIdAndUserId(sessionId, userId)
                .orElseThrow(() -> new StudySessionNotFoundException(
                        "Không tìm thấy phiên học"
                ));
    }

    private long sumClosedSegments(StudySession session) {

        if (session.getId() == null) {
            return 0L;
        }

        return studySessionRepository.sumClosedSegmentSeconds(session.getId());
    }

    public StudySessionResponse toResponse(StudySession session) {
        return toResponse(session, Instant.now());
    }

    /** Dung response voi moc gio server da chot. */
    public StudySessionResponse toResponse(StudySession session, Instant now) {

        long currentSegmentSeconds = 0L;
        Instant currentSegmentStartedAt = null;

        if (session.getStatus() == StudySessionStatus.STUDYING) {

            Optional<StudySessionSegment> open = findOpenSegment(session.getId());

            if (open.isPresent()) {

                StudySessionSegment segment = open.get();
                currentSegmentStartedAt = segment.getStartedAt();

                Instant effectiveEnd = timePolicy.effectiveEnd(
                        segment.getStartedAt(),
                        session.getLastHeartbeatAt(),
                        now
                );

                currentSegmentSeconds = timePolicy.secondsBetween(
                        segment.getStartedAt(),
                        effectiveEnd
                );
            }
        }

        long total = (session.getTotalActiveSeconds() == null
                ? 0L
                : session.getTotalActiveSeconds()) + currentSegmentSeconds;

        return new StudySessionResponse(
                session.getId(),
                session.getActivityType(),
                session.getStatus(),
                session.getStartedAt(),
                session.getEndedAt(),
                total,
                currentSegmentSeconds,
                currentSegmentStartedAt,
                now,
                session.getLastHeartbeatAt(),
                session.getClosedReason()
        );
    }

    public StudyTimePolicy getTimePolicy() {
        return timePolicy;
    }
}
