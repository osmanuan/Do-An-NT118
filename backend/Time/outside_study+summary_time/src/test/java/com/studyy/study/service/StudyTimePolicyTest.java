package com.studyy.study.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Test cho chinh sach thoi gian — phan quan trong nhat cua PR.
 *
 * <p>Cac case nay truoc day khong ton tai: server cong thoi gian tu
 * {@code startedAt} den {@code now}, nen app bi kill qua dem se tao ra
 * hang chuc gio hoc ao.
 */
class StudyTimePolicyTest {

    private final StudyTimePolicy policy =
            new StudyTimePolicy(120, 60, 43200);

    private static final Instant T0 =
            Instant.parse("2026-11-09T10:00:00Z");

    @Test
    @DisplayName("Co heartbeat moi: dong dung tai now")
    void effectiveEndUsesNowWhenHeartbeatIsFresh() {

        Instant now = T0.plusSeconds(600);

        Instant end = policy.effectiveEnd(T0, now.minusSeconds(30), now);

        assertEquals(now, end);
    }

    @Test
    @DisplayName("Heartbeat cu 10 gio: chi cong toi heartbeat + grace")
    void effectiveEndClampsToHeartbeatPlusGrace() {

        Instant lastHeartbeat = T0.plusSeconds(300);
        Instant now = T0.plusSeconds(36000);

        Instant end = policy.effectiveEnd(T0, lastHeartbeat, now);

        assertEquals(lastHeartbeat.plusSeconds(60), end);
    }

    @Test
    @DisplayName("Chua co heartbeat: chan tren bang max segment")
    void effectiveEndClampsToMaxSegment() {

        Instant now = T0.plusSeconds(100000);

        Instant end = policy.effectiveEnd(T0, null, now);

        assertEquals(T0.plusSeconds(43200), end);
    }

    @Test
    @DisplayName("Heartbeat nam truoc segment: khong lui truoc startedAt")
    void effectiveEndNeverGoesBeforeStart() {

        Instant now = T0.plusSeconds(100);
        Instant staleHeartbeat = T0.minusSeconds(3600);

        Instant end = policy.effectiveEnd(T0, staleHeartbeat, now);

        assertEquals(T0, end);
    }

    @Test
    @DisplayName("secondsBetween lam tron den giay gan nhat, khong cat cut")
    void secondsBetweenRoundsInsteadOfTruncating() {

        Instant from = Instant.parse("2026-11-09T10:00:00.000Z");

        // 0.6s: Duration.getSeconds() tra 0, Math.round tra 1.
        assertEquals(1L, policy.secondsBetween(from, from.plusMillis(600)));

        // 0.4s: ca hai deu 0.
        assertEquals(0L, policy.secondsBetween(from, from.plusMillis(400)));

        // 1.6s -> 2s
        assertEquals(2L, policy.secondsBetween(from, from.plusMillis(1600)));
    }

    @Test
    @DisplayName("Moc thoi gian null hoac dao nguoc: 0 giay, khong am")
    void secondsBetweenHandlesInvalidRanges() {

        Instant from = Instant.parse("2026-11-09T10:00:00Z");

        assertEquals(0L, policy.secondsBetween(null, from));
        assertEquals(0L, policy.secondsBetween(from, null));
        assertEquals(0L, policy.secondsBetween(from, from.minusSeconds(10)));
        assertEquals(0L, policy.secondsBetween(from, from));
    }

    @Test
    @DisplayName("Nhieu lan pause/resume khong bi tru dan giay")
    void repeatedSegmentsDoNotLoseSeconds() {

        long total = 0L;

        for (int i = 0; i < 10; i++) {
            Instant start = T0.plusSeconds(i * 100L);
            total += policy.secondsBetween(start, start.plusMillis(60_600));
        }

        // 60.6s * 10 = 606s; neu cat cut (Duration.getSeconds) se chi con 600s.
        assertEquals(610L, total);
        assertTrue(total > 600L);
    }
}
