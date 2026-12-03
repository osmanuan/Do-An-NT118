package com.studyy.study.repository;

import com.studyy.study.entity.StudySession;
import com.studyy.study.enums.StudyActivityType;
import com.studyy.study.enums.StudySessionStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface StudySessionRepository
        extends JpaRepository<StudySession, Long> {

    Optional<StudySession> findFirstByUserIdAndStatusIn(
            Long userId,
            Collection<StudySessionStatus> statuses
    );

    Optional<StudySession> findByIdAndUserId(
            Long id,
            Long userId
    );

    /** Dung cho job quet phien treo. */
    List<StudySession> findByStatusIn(
            Collection<StudySessionStatus> statuses
    );

    /**
     * Tinh lai tong thoi gian hoc tu cac segment da dong.
     *
     * <p>Segment la nguon su that; {@code study_sessions.total_active_seconds}
     * chi la cache de doc nhanh. Ham nay dung de doi soat sau moi lan dong
     * segment, tranh truong hop mot bug cong don lam sai vinh vien.
     */
    /** Tổng giây các phiên đã kết thúc của một loại, bắt đầu trong [from, to). */
    @Query("""
            SELECT COALESCE(SUM(s.totalActiveSeconds), 0)
              FROM StudySession s
             WHERE s.userId = :userId
               AND s.activityType = :type
               AND s.status = :status
               AND s.startedAt >= :from
               AND s.startedAt < :to
            """)
    long sumCompletedSeconds(
            @Param("userId") Long userId,
            @Param("type") StudyActivityType type,
            @Param("status") StudySessionStatus status,
            @Param("from") java.time.Instant from,
            @Param("to") java.time.Instant to
    );

    @Query("""
            SELECT COALESCE(SUM(sg.durationSeconds), 0)
              FROM StudySessionSegment sg
             WHERE sg.session.id = :sessionId
               AND sg.durationSeconds IS NOT NULL
            """)
    long sumClosedSegmentSeconds(@Param("sessionId") Long sessionId);
}
