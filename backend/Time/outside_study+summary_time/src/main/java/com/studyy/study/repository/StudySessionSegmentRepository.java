package com.studyy.study.repository;

import com.studyy.study.entity.StudySessionSegment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface StudySessionSegmentRepository
        extends JpaRepository<StudySessionSegment, Long> {

    Optional<StudySessionSegment>
    findFirstBySessionIdAndEndedAtIsNull(Long sessionId);

    /** Cac doan hoc cua mot nguoi dung cham vao khoang {@code [from, to)}. */
    @Query("""
            SELECT sg
              FROM StudySessionSegment sg
              JOIN FETCH sg.session s
             WHERE s.userId = :userId
               AND sg.startedAt < :to
               AND (sg.endedAt IS NULL OR sg.endedAt > :from)
            """)
    List<StudySessionSegment> findOverlapping(
            @Param("userId") Long userId,
            @Param("from") Instant from,
            @Param("to") Instant to
    );
}
