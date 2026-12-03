package com.studyy.study.service;

import com.studyy.study.dto.StudySessionResponse;
import com.studyy.study.entity.StudySession;
import com.studyy.study.enums.StudyActivityType;
import com.studyy.study.enums.StudyClosedReason;
import com.studyy.study.enums.StudySessionStatus;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Nghiep vu hoc ngoai app (up mat dien thoai xuong ban).
 *
 * <p>Vong doi: WAITING → (face-down) STUDYING → (pick-up) PAUSED → ...
 * ket thuc bang {@code endSession}.
 *
 * <p>Loi cu: {@code pickUp} tu cong {@code totalActiveSeconds} bang
 * {@code Duration.getSeconds()} (cat cut) va khong co heartbeat, nen khi app
 * bi kill giua chung, lan {@code pick-up} sau cong ca khoang thoi gian app
 * khong chay. Gio moi thao tac deu di qua {@link StudySessionService} de
 * dung chung {@code StudyTimePolicy} (cat tai heartbeat cuoi) va doi soat
 * total tu segment.
 */
@Service
public class OutsideStudyService {

    private final StudySessionService studySessionService;

    public OutsideStudyService(StudySessionService studySessionService) {
        this.studySessionService = studySessionService;
    }

    @Transactional
    public StudySessionResponse startOutsideStudy(Long userId) {

        return studySessionService.startSession(
                userId,
                StudyActivityType.OUTSIDE_STUDY
        );
    }

    /**
     * Bat dau ghi nhan thoi gian (up mat xuong ban).
     *
     * <p>Idempotent: dang STUDYING roi thi tra lai trang thai hien tai thay
     * vi nem loi — client co the retry sau khi mat mang.
     */
    @Transactional
    public StudySessionResponse faceDown(Long sessionId, Long userId) {

        StudySession session = getOutsideStudySession(sessionId, userId);

        if (session.getStatus() == StudySessionStatus.STUDYING) {
            return studySessionService.toResponse(session);
        }

        if (session.getStatus() != StudySessionStatus.WAITING
                && session.getStatus() != StudySessionStatus.PAUSED) {

            throw new IllegalStateException(
                    "Phiên học hiện không thể chuyển sang trạng thái STUDYING"
            );
        }

        Instant now = Instant.now();

        // Moc heartbeat moi: neu app vua thuc day sau khi bi kill, heartbeat
        // cu da qua han; dat lai de doan hoc vua mo khong bi cat ngay.
        session.setLastHeartbeatAt(now);
        session.setStatus(StudySessionStatus.STUDYING);

        session = studySessionService.save(session);

        // Khong con segment mo sau pickUp, nhung goi cho chac chan.
        studySessionService.closeOpenSegment(
                session,
                now,
                StudyClosedReason.MANUAL
        );

        studySessionService.openSegment(session, now);

        return studySessionService.toResponse(session, now);
    }

    /**
     * Tam dung ghi nhan thoi gian (nhac mat len).
     *
     * <p>Idempotent: dang PAUSED thi tra lai trang thai, khong 409.
     */
    @Transactional
    public StudySessionResponse pickUp(Long sessionId, Long userId) {

        StudySession session = getOutsideStudySession(sessionId, userId);

        if (session.getStatus() == StudySessionStatus.PAUSED) {
            return studySessionService.toResponse(session);
        }

        if (session.getStatus() != StudySessionStatus.STUDYING) {
            throw new IllegalStateException(
                    "Phiên học hiện không ở trạng thái STUDYING"
            );
        }

        Instant now = Instant.now();

        // Dong segment tai moc hieu luc (khong vuot heartbeat cuoi) va doi
        // soat lai total tu cac segment da dong.
        studySessionService.closeOpenSegment(
                session,
                now,
                StudyClosedReason.MANUAL
        );

        session.setStatus(StudySessionStatus.PAUSED);
        session = studySessionService.save(session);

        return studySessionService.toResponse(session, now);
    }

    @Transactional
    public StudySessionResponse endOutsideStudy(Long sessionId, Long userId) {

        getOutsideStudySession(sessionId, userId);

        return studySessionService.endSession(sessionId, userId);
    }

    /**
     * Phien hoc ngoai app dang hoat dong, hoac {@code null} neu khong co.
     */
    @Transactional(readOnly = true)
    public StudySessionResponse getActiveOutsideStudy(Long userId) {

        StudySessionResponse response =
                studySessionService.findActiveSession(userId).orElse(null);

        if (response == null) {
            return null;
        }

        if (response.activityType() != StudyActivityType.OUTSIDE_STUDY) {
            throw new IllegalStateException(
                    "Phiên học đang hoạt động không phải học ngoài app"
            );
        }

        return response;
    }

    private StudySession getOutsideStudySession(
            Long sessionId,
            Long userId
    ) {

        StudySession session =
                studySessionService.requireSession(sessionId, userId);

        if (session.getActivityType() != StudyActivityType.OUTSIDE_STUDY) {
            throw new IllegalStateException(
                    "Phiên học này không phải học ngoài app"
            );
        }

        return session;
    }
}
