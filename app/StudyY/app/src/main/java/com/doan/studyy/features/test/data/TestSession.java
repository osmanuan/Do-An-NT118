package com.doan.studyy.features.test.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.data.model.TestAttemptRemote;
import com.doan.studyy.data.model.TestDetailRemote;

import java.util.ArrayList;
import java.util.List;

/**
 * Một lượt làm bài đang diễn ra (chỉ giữ trong bộ nhớ). Các màn làm bài, sơ đồ
 * câu hỏi, kết quả và xem lại cùng đọc một đối tượng này.
 *
 * <p>Có hai loại lượt: lượt của server (có {@link #attemptId()}; đáp án đúng chỉ
 * biết sau khi nộp, điểm do server chấm) và lượt cục bộ "làm lại câu sai" (không
 * có attempt, đáp án đúng đã biết nên tự chấm).
 */
public final class TestSession {

    /** Câu hỏi; {@code correct} là -1 khi chưa biết (lượt của server trước khi nộp). */
    public static final class Question {
        public final long id;
        public final String text;
        public final String[] options;
        public final long[] optionIds;
        public final int correct;

        public Question(long id, @NonNull String text, @NonNull String[] options,
                        @NonNull long[] optionIds, int correct) {
            this.id = id;
            this.text = text;
            this.options = options;
            this.optionIds = optionIds;
            this.correct = correct;
        }
    }

    private static TestSession current;
    private static long selectedTestId;

    private final long testId;
    private final String title;
    private final long attemptId;
    private final int durationSeconds;
    private final List<Question> questions;
    private final int[] answers;
    private final boolean[] flagged;
    private final long startedAt;
    private long finishedAt;
    private int index;
    private boolean retry;
    @Nullable
    private TestAttemptRemote result;

    private TestSession(long testId, String title, long attemptId, int durationSeconds,
                        List<Question> questions, long now) {
        this.testId = testId;
        this.title = title;
        this.attemptId = attemptId;
        this.durationSeconds = durationSeconds;
        this.questions = questions;
        this.answers = new int[questions.size()];
        this.flagged = new boolean[questions.size()];
        java.util.Arrays.fill(answers, -1);
        this.startedAt = now;
    }

    /** Đề người dùng vừa chọn ở danh sách; màn chi tiết đọc lại giá trị này. */
    public static void select(long testId) {
        selectedTestId = testId;
    }

    public static long selectedTestId() {
        return selectedTestId;
    }

    @NonNull
    public static List<Question> toQuestions(@NonNull TestDetailRemote detail) {
        List<Question> out = new ArrayList<>();
        for (TestDetailRemote.Question q : detail.getQuestions()) {
            List<TestDetailRemote.Option> opts = q.getOptions();
            String[] texts = new String[opts.size()];
            long[] ids = new long[opts.size()];
            for (int i = 0; i < opts.size(); i++) {
                texts[i] = opts.get(i).getContent();
                ids[i] = opts.get(i).getId();
            }
            out.add(new Question(q.getId(), q.getContent(), texts, ids, -1));
        }
        return out;
    }

    /** Lượt làm của server: {@code attempt} lấy từ {@code POST /tests/{id}/attempts}. */
    @NonNull
    public static TestSession start(@NonNull TestDetailRemote detail,
                                    @NonNull TestAttemptRemote attempt, long now) {
        current = new TestSession(detail.getId(), detail.getTitle(), attempt.getAttemptId(),
                detail.getDurationSeconds(), toQuestions(detail), now);
        return current;
    }

    /** Làm lại cả đề: cùng câu hỏi, lượt (attempt) mới. */
    @NonNull
    public static TestSession startAgain(@NonNull TestSession old,
                                         @NonNull TestAttemptRemote attempt, long now) {
        List<Question> fresh = new ArrayList<>();
        for (Question q : old.questions) {
            fresh.add(new Question(q.id, q.text, q.options, q.optionIds, -1));
        }
        current = new TestSession(old.testId, old.title, attempt.getAttemptId(),
                old.durationSeconds, fresh, now);
        return current;
    }

    /** Lượt cục bộ làm lại các câu sai: không gọi server, không ghi đè kết quả. */
    @NonNull
    public static TestSession startRetry(@NonNull TestSession old,
                                         @NonNull List<Question> wrong, long now) {
        current = new TestSession(old.testId, old.title, 0, old.durationSeconds,
                new ArrayList<>(wrong), now);
        current.retry = true;
        return current;
    }

    /** Dùng cho test: lượt cục bộ từ danh sách câu có đáp án đúng. */
    @NonNull
    public static TestSession startLocal(long testId, @NonNull String title, int durationSeconds,
                                         @NonNull List<Question> questions, long now) {
        current = new TestSession(testId, title, 0, durationSeconds,
                new ArrayList<>(questions), now);
        return current;
    }

    public boolean isRetry() {
        return retry;
    }

    public boolean isFinished() {
        return finishedAt != 0;
    }

    /** Lượt đang làm; null nếu người dùng chưa bắt đầu đề nào. */
    @Nullable
    public static TestSession currentOrNull() {
        return current;
    }

    /** Màn nào cũng cần lượt hiện tại; nếu mất (process bị hủy) thì {@link IllegalStateException}. */
    @NonNull
    public static TestSession current() {
        if (current == null) {
            throw new IllegalStateException("Chưa có lượt làm bài nào.");
        }
        return current;
    }

    public long testId() {
        return testId;
    }

    @NonNull
    public String title() {
        return title;
    }

    /** 0 với lượt cục bộ. */
    public long attemptId() {
        return attemptId;
    }

    public int durationSeconds() {
        return durationSeconds;
    }

    public int size() {
        return questions.size();
    }

    @NonNull
    public Question question(int i) {
        return questions.get(i);
    }

    @NonNull
    public List<Question> questions() {
        return new ArrayList<>(questions);
    }

    public int index() {
        return index;
    }

    public void setIndex(int i) {
        index = Math.max(0, Math.min(i, size() - 1));
    }

    public int answer(int i) {
        return answers[i];
    }

    public void select(int i, int option) {
        answers[i] = option;
    }

    public boolean isFlagged(int i) {
        return flagged[i];
    }

    public void toggleFlag(int i) {
        flagged[i] = !flagged[i];
    }

    public int answeredCount() {
        int n = 0;
        for (int a : answers) {
            if (a >= 0) {
                n++;
            }
        }
        return n;
    }

    public int flaggedCount() {
        return flaggedIndexes().size();
    }

    @NonNull
    public List<Integer> flaggedIndexes() {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < flagged.length; i++) {
            if (flagged[i]) {
                out.add(i);
            }
        }
        return out;
    }

    /** Ghi kết quả server chấm sau khi nộp. */
    public void setResult(@NonNull TestAttemptRemote value) {
        result = value;
    }

    public boolean hasResult() {
        return result != null;
    }

    public int correctCount() {
        if (result != null) {
            return result.getCorrectCount();
        }
        int n = 0;
        for (int i = 0; i < answers.length; i++) {
            if (questions.get(i).correct >= 0 && answers[i] == questions.get(i).correct) {
                n++;
            }
        }
        return n;
    }

    /** Câu sai gồm cả câu bỏ trống (chỉ chính xác với lượt cục bộ; lượt server dùng review). */
    @NonNull
    public List<Integer> wrongIndexes() {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < answers.length; i++) {
            if (answers[i] != questions.get(i).correct) {
                out.add(i);
            }
        }
        return out;
    }

    public int percent() {
        return size() == 0 ? 0 : Math.round(correctCount() * 100f / size());
    }

    public void finish(long now) {
        if (finishedAt == 0) {
            finishedAt = now;
        }
    }

    public long durationElapsedSeconds() {
        long end = finishedAt == 0 ? System.currentTimeMillis() : finishedAt;
        return Math.max(0, (end - startedAt) / 1000);
    }

    public long remainingSeconds(long now) {
        long left = durationSeconds - (now - startedAt) / 1000;
        return Math.max(0, left);
    }
}
