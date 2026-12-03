package com.studyy.study.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

/**
 * Chinh sach thoi gian cho phien hoc.
 *
 * <p>Van de goc: {@code Duration.between(segment.startedAt, now)} dung
 * {@code now} = luc client goi API. Neu app bi kill / het pin / mat mang
 * luc 22:30 va nguoi dung mo lai luc 08:00 sang hom sau, segment se duoc
 * tinh 10 tieng hoc.
 *
 * <p>Chinh sach:
 * <ol>
 *   <li>Co heartbeat → chi tin toi {@code lastHeartbeatAt + grace}.</li>
 *   <li>Chua tung co heartbeat (client cu) → dung moc bat dau segment.</li>
 *   <li>Luon chan tren cung bang {@code maxSegmentDuration}.</li>
 * </ol>
 */
@Component
public class StudyTimePolicy {

    private final Duration heartbeatTimeout;
    private final Duration heartbeatGrace;
    private final Duration maxSegmentDuration;

    public StudyTimePolicy(
            @Value("${app.study.heartbeat-timeout-seconds:120}")
            long heartbeatTimeoutSeconds,
            @Value("${app.study.heartbeat-grace-seconds:60}")
            long graceSeconds,
            @Value("${app.study.max-segment-seconds:43200}")
            long maxSegmentSeconds
    ) {
        this.heartbeatTimeout = Duration.ofSeconds(heartbeatTimeoutSeconds);
        this.heartbeatGrace = Duration.ofSeconds(graceSeconds);
        this.maxSegmentDuration = Duration.ofSeconds(maxSegmentSeconds);
    }

    public Duration getHeartbeatTimeout() {
        return heartbeatTimeout;
    }

    public Duration getHeartbeatGrace() {
        return heartbeatGrace;
    }

    public Duration maxSegmentDuration() {
        return maxSegmentDuration;
    }

    /**
     * Thoi diem dung de dong segment.
     *
     * @param segmentStartedAt luc bat dau doan hoc
     * @param lastHeartbeatAt  heartbeat cuoi cung, null neu chua co
     * @param now              gio server hien tai
     */
    public Instant effectiveEnd(
            Instant segmentStartedAt,
            Instant lastHeartbeatAt,
            Instant now
    ) {

        Instant candidate = now;

        if (lastHeartbeatAt != null) {
            // Chi tin toi moc heartbeat cuoi + khoan an han.
            Instant trusted = lastHeartbeatAt.plus(heartbeatGrace);
            if (trusted.isBefore(candidate)) {
                candidate = trusted;
            }
        }

        // Chan tren cung tuyet doi.
        Instant ceiling = segmentStartedAt.plus(maxSegmentDuration);
        if (ceiling.isBefore(candidate)) {
            candidate = ceiling;
        }

        // Khong bao gio lui truoc luc bat dau.
        if (candidate.isBefore(segmentStartedAt)) {
            return segmentStartedAt;
        }

        return candidate;
    }

    /**
     * Do dai (giay) giua hai moc, lam tron den giay gan nhat.
     *
     * <p>Dung {@code Math.round} thay vi {@code Duration.getSeconds()} de
     * khong bi tru dan ~1 giay moi lan pause/resume.
     */
    public long secondsBetween(Instant from, Instant to) {

        if (from == null || to == null || !to.isAfter(from)) {
            return 0L;
        }

        long millis = Duration.between(from, to).toMillis();

        return Math.max(0L, Math.round(millis / 1000.0));
    }
}
