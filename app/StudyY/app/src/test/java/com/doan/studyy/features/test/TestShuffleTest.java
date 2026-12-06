package com.doan.studyy.features.test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.doan.studyy.data.local.db.StudyYDb;
import com.doan.studyy.features.test.data.TestRepository;
import com.doan.studyy.features.test.data.model.Question;

import org.junit.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Xáo trộn câu/đáp án: thứ tự ổn định theo seed và khóa đáp án luôn trỏ đúng đáp án đúng. */
public class TestShuffleTest {

    private static List<Question> sample(int n) {
        List<Question> list = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            // đáp án đúng là "đúng i" ở vị trí i % 4
            int correct = i % 4;
            String[] t = new String[4];
            long[] ids = new long[4];
            for (int k = 0; k < 4; k++) {
                t[k] = k == correct ? "đúng " + i : "sai " + i + "-" + k;
                ids[k] = i * 10L + k + 1;
            }
            list.add(new Question(100L + i, i + 1, "Câu " + i, t[0], t[1], t[2], t[3], correct, ids));
        }
        return list;
    }

    private static String key(List<Question> qs) {
        StringBuilder sb = new StringBuilder();
        for (Question q : qs) {
            sb.append(TestRepository.indexToChoiceChar(q.getCorrectOption()));
        }
        return sb.toString();
    }

    private static StudyYDb.ExamInformation exam(boolean q, boolean a) {
        StudyYDb.ExamInformation e = new StudyYDb.ExamInformation();
        e.shuffleQuestions = q;
        e.shuffleAnswers = a;
        return e;
    }

    @Test
    public void noShuffleReturnsSameInstance() {
        List<Question> qs = sample(5);
        TestRepository.Shuffled s = TestRepository.applyShuffle(exam(false, false), qs, key(qs), 7L);
        assertSame(qs, s.questions);
        assertEquals(key(qs), s.answerKey);
    }

    @Test
    public void sameSeedGivesSameOrder() {
        List<Question> qs = sample(12);
        TestRepository.Shuffled a = TestRepository.applyShuffle(exam(true, true), qs, key(qs), 42L);
        TestRepository.Shuffled b = TestRepository.applyShuffle(exam(true, true), qs, key(qs), 42L);
        assertEquals(a.answerKey, b.answerKey);
        for (int i = 0; i < qs.size(); i++) {
            assertEquals(a.questions.get(i).getQuestionId(), b.questions.get(i).getQuestionId());
            assertEquals(a.questions.get(i).getOption1(), b.questions.get(i).getOption1());
        }
    }

    @Test
    public void shuffleQuestionsKeepsAllQuestionsAndKeyFollowsThem() {
        List<Question> qs = sample(12);
        TestRepository.Shuffled s = TestRepository.applyShuffle(exam(true, false), qs, key(qs), 3L);
        Set<Long> ids = new HashSet<>();
        for (int i = 0; i < s.questions.size(); i++) {
            Question q = s.questions.get(i);
            ids.add(q.getQuestionId());
            // đáp án đúng vẫn nằm ở vị trí gốc (không xáo đáp án) và key khớp
            assertEquals(TestRepository.indexToChoiceChar(q.getCorrectOption()), s.answerKey.charAt(i));
            assertTrue(q.getOptionText(q.getCorrectOption()).startsWith("đúng "));
            assertEquals(i + 1, q.getQuestionOrder());
        }
        assertEquals(12, ids.size());
        boolean moved = false;
        for (int i = 0; i < qs.size(); i++) {
            if (qs.get(i).getQuestionId() != s.questions.get(i).getQuestionId()) {
                moved = true;
            }
        }
        assertTrue("thứ tự phải đổi với 12 câu", moved);
    }

    @Test
    public void shuffleAnswersMovesCorrectOptionButKeyStillPointsToIt() {
        List<Question> qs = sample(20);
        TestRepository.Shuffled s = TestRepository.applyShuffle(exam(false, true), qs, key(qs), 9L);
        boolean anyMoved = false;
        for (int i = 0; i < s.questions.size(); i++) {
            Question q = s.questions.get(i);
            int correct = TestRepository.choiceCharToIndex(s.answerKey.charAt(i));
            assertEquals(correct, q.getCorrectOption());
            assertTrue("đáp án đúng phải đúng nội dung", q.getOptionText(correct).startsWith("đúng "));
            // id đáp án đi theo nội dung: id của đáp án đúng gốc = i*10 + (i%4) + 1
            assertEquals(i * 10L + (i % 4) + 1, q.getOptionId(correct));
            if (correct != i % 4) {
                anyMoved = true;
            }
        }
        assertTrue("ít nhất một câu bị đổi vị trí đáp án đúng", anyMoved);
    }

    @Test
    public void emptyAnswerKeyStaysEmpty() {
        List<Question> qs = sample(4);
        TestRepository.Shuffled s = TestRepository.applyShuffle(exam(true, true), qs, "", 5L);
        assertEquals("", s.answerKey);
        assertEquals(4, s.questions.size());
    }
}
