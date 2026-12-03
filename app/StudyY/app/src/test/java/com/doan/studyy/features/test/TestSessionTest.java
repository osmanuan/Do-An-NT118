package com.doan.studyy.features.test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.doan.studyy.features.test.data.TestSession;
import com.doan.studyy.features.test.data.TestSession.Question;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class TestSessionTest {

    private static List<Question> questions() {
        List<Question> list = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            list.add(new Question(i, "Câu " + i, new String[]{"A", "B", "C", "D"},
                    new long[]{i * 10L, i * 10L + 1, i * 10L + 2, i * 10L + 3}, i % 4));
        }
        return list;
    }

    private TestSession newSession() {
        return TestSession.startLocal(1, "De", 600, questions(), 0L);
    }

    @Test
    public void unansweredCountsAsWrong() {
        TestSession s = newSession();
        assertEquals(0, s.correctCount());
        assertEquals(s.size(), s.wrongIndexes().size());
        assertEquals(0, s.percent());
    }

    @Test
    public void scoringCountsOnlyCorrectAnswers() {
        TestSession s = newSession();
        s.select(0, s.question(0).correct);
        s.select(1, (s.question(1).correct + 1) % 4);
        assertEquals(1, s.correctCount());
        assertEquals(2, s.answeredCount());
        assertFalse(s.wrongIndexes().contains(0));
        assertTrue(s.wrongIndexes().contains(1));
        assertEquals(Math.round(100f / s.size()), s.percent());
    }

    @Test
    public void indexIsClamped() {
        TestSession s = newSession();
        s.setIndex(-5);
        assertEquals(0, s.index());
        s.setIndex(999);
        assertEquals(s.size() - 1, s.index());
    }

    @Test
    public void flagToggles() {
        TestSession s = newSession();
        s.toggleFlag(2);
        assertEquals(1, s.flaggedCount());
        assertTrue(s.flaggedIndexes().contains(2));
        s.toggleFlag(2);
        assertEquals(0, s.flaggedCount());
    }

    @Test
    public void remainingUsesGivenClock() {
        TestSession s = newSession();
        assertEquals(600L - 30, s.remainingSeconds(30_000L));
        assertEquals(0L, s.remainingSeconds(Long.MAX_VALUE / 2));
    }

    @Test
    public void retrySessionIsMarkedAndLocal() {
        TestSession first = newSession();
        assertFalse(first.isRetry());
        TestSession retry = TestSession.startRetry(first, first.questions().subList(0, 2), 0L);
        assertTrue(retry.isRetry());
        assertEquals(2, retry.size());
        assertEquals(0L, retry.attemptId());
    }
}
