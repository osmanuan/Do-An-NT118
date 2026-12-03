package com.studyy.study.service;

import com.studyy.study.dto.StudyStatisticsResponse;
import com.studyy.study.entity.StudySession;
import com.studyy.study.entity.StudySessionSegment;
import com.studyy.study.repository.StudySessionSegmentRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * Thong ke thoi gian hoc tu cac segment that.
 *
 * <p>Segment da dong lay moc that cua no; segment dang mo duoc chot tai
 * {@link StudyTimePolicy#effectiveEnd} nhu cach tinh o phien hoc, nen so
 * lieu khong phong len khi app bi kill.
 */
@Service
public class StudyStatisticsService {

    private static final int RECENT_DAYS = 7;

    private final StudySessionSegmentRepository segmentRepository;
    private final StudyTimePolicy timePolicy;

    public StudyStatisticsService(
            StudySessionSegmentRepository segmentRepository,
            StudyTimePolicy timePolicy
    ) {
        this.segmentRepository = segmentRepository;
        this.timePolicy = timePolicy;
    }

    @Transactional(readOnly = true)
    public StudyStatisticsResponse statistics(
            Long userId,
            YearMonth month,
            ZoneId zone
    ) {
        return statistics(userId, month, zone, Instant.now());
    }

    @Transactional(readOnly = true)
    public StudyStatisticsResponse statistics(
            Long userId,
            YearMonth month,
            ZoneId zone,
            Instant now
    ) {

        LocalDate today = now.atZone(zone).toLocalDate();

        Instant monthFrom = month.atDay(1).atStartOfDay(zone).toInstant();
        Instant monthTo = month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant();

        Instant recentFrom = today.minusDays(RECENT_DAYS - 1L)
                .atStartOfDay(zone).toInstant();
        Instant todayTo = today.plusDays(1).atStartOfDay(zone).toInstant();

        Instant from = monthFrom.isBefore(recentFrom) ? monthFrom : recentFrom;
        Instant to = monthTo.isAfter(todayTo) ? monthTo : todayTo;

        List<StudyStatisticsCalculator.Interval> intervals = new ArrayList<>();

        for (StudySessionSegment segment
                : segmentRepository.findOverlapping(userId, from, to)) {

            StudySession session = segment.getSession();

            Instant end = segment.getEndedAt() != null
                    ? segment.getEndedAt()
                    : timePolicy.effectiveEnd(
                            segment.getStartedAt(),
                            session.getLastHeartbeatAt(),
                            now
                    );

            if (end.isAfter(segment.getStartedAt())) {
                intervals.add(new StudyStatisticsCalculator.Interval(
                        segment.getStartedAt(),
                        end,
                        session.getActivityType()
                ));
            }
        }

        return StudyStatisticsCalculator.compute(intervals, month, now, zone);
    }
}
