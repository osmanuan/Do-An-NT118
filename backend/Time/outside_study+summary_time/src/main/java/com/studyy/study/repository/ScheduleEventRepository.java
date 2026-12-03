package com.studyy.study.repository;

import com.studyy.study.entity.ScheduleEvent;
import com.studyy.study.enums.ScheduleSource;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ScheduleEventRepository extends JpaRepository<ScheduleEvent, UUID> {

    long countByUserIdAndDeletedAtIsNull(Long userId);

    /** Tìm cả bản ghi đã xoá mềm để đồng bộ có thể hồi sinh. */
    Optional<ScheduleEvent> findByUserIdAndSourceAndExternalId(
            Long userId, ScheduleSource source, String externalId);

    /**
     * Sự kiện còn sống có thể xuất hiện trong [from, to): sự kiện đơn thì phải
     * giao với khoảng, sự kiện lặp thì chỉ cần bắt đầu trước {@code to}
     * (client tự mở rộng lặp).
     */
    @Query("""
            SELECT e FROM ScheduleEvent e
             WHERE e.userId = :userId
               AND e.deletedAt IS NULL
               AND e.startAt < :to
               AND (e.recurrence <> com.studyy.study.enums.ScheduleRecurrence.NONE
                    OR e.endAt > :from)
             ORDER BY e.startAt
            """)
    List<ScheduleEvent> findVisible(
            @Param("userId") Long userId,
            @Param("from") Instant from,
            @Param("to") Instant to
    );
}
