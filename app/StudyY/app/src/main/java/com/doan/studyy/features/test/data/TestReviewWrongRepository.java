package com.doan.studyy.features.test.data;

import android.app.Application;

import androidx.annotation.NonNull;

import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.core.network.ApiException;
import com.doan.studyy.data.local.db.StudyYDb;
import com.doan.studyy.data.model.TestReviewRemote;
import com.doan.studyy.data.model.TestSummaryRemote;
import com.doan.studyy.features.test.data.model.Question;
import com.doan.studyy.features.test.data.model.ReviewWrong;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/** Nguồn dữ liệu cho màn xem lại các câu làm sai và chuẩn bị làm lại câu sai cục bộ. */
public class TestReviewWrongRepository extends TestRepository {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    public TestReviewWrongRepository() {
        super();
    }

    public TestReviewWrongRepository(@NonNull Application application) {
        super(application);
    }


    // ==================== DỮ LIỆU CỤC BỘ (ROOMDB) ====================

    public void loadLocalWrongQuestions(
            long testId,
            long attemptId,
            @NonNull Consumer<List<ReviewWrong>> callback
    ) {
        if (testDao == null) {
            MAIN_HANDLER.post(() -> callback.accept(new ArrayList<>()));
            return;
        }
        DB_EXECUTOR.execute(() -> {
            List<ReviewWrong> wrongItems = buildLocalWrongList(testId, attemptId);
            MAIN_HANDLER.post(() -> callback.accept(wrongItems));
        });
    }

    public void prepareRetryWrongQuestions(
            long testId,
            @NonNull List<ReviewWrong> wrongItems,
            @NonNull Runnable onDone
    ) {
        if (testDao == null) {
            MAIN_HANDLER.post(onDone);
            return;
        }
        DB_EXECUTOR.execute(() -> {
            StudyYDb.ExamInformation exam = testDao.getExam(testId);
            List<Question> fullQuestions = exam != null
                    ? deserializeQuestions(exam.questions)
                    : new ArrayList<>();

            List<Question> wrongQuestions = new ArrayList<>(wrongItems.size());
            for (int i = 0; i < wrongItems.size(); i++) {
                ReviewWrong item = wrongItems.get(i);
                String[] opts = item.getOptionTexts();
                long[] optIds = item.getOptionIds();
                int correctIdx = item.getCorrectOptionIndex();

                if ((opts == null || opts.length == 0) && item.getQuestionIndex() >= 0
                        && item.getQuestionIndex() < fullQuestions.size()) {
                    Question src = fullQuestions.get(item.getQuestionIndex());
                    opts = new String[]{src.getOption1(), src.getOption2(), src.getOption3(), src.getOption4()};
                    if (optIds == null) {
                        optIds = src.getOptionIds();
                    }
                    if (correctIdx < 0) {
                        correctIdx = src.getCorrectOption();
                    }
                }

                String o1 = opts != null && opts.length > 0 ? opts[0] : null;
                String o2 = opts != null && opts.length > 1 ? opts[1] : null;
                String o3 = opts != null && opts.length > 2 ? opts[2] : null;
                String o4 = opts != null && opts.length > 3 ? opts[3] : null;

                wrongQuestions.add(new Question(
                        item.getQuestionId(),
                        i + 1,
                        item.getQuestionText(),
                        o1,
                        o2,
                        o3,
                        o4,
                        correctIdx,
                        optIds
                ));
            }

            long durationMs = (exam != null && exam.givenTime > 0L)
                    ? exam.givenTime * 1000L
                    : Math.max(60L, wrongQuestions.size() * 60L) * 1000L;
            if (exam == null) {
                StudyYDb.ExamInformation stubExam = new StudyYDb.ExamInformation();
                stubExam.eid = testId;
                stubExam.givenTitle = "Bài kiểm tra #" + testId;
                stubExam.desc = "";
                stubExam.questionNum = wrongQuestions.size();
                stubExam.givenTime = Math.max(1L, durationMs / 1000L);
                stubExam.status = TestSummaryRemote.PUBLISHED;
                stubExam.isOwner = false;
                stubExam.tabType = "";
                testDao.upsertExam(stubExam);
            }
            StudyYDb.TestRecord wrongRecord = new StudyYDb.TestRecord();
            wrongRecord.eid = testId;
            wrongRecord.attemptId = 0L;
            wrongRecord.attemptNo = 0;
            wrongRecord.userChoice = repeatZero(wrongQuestions.size());
            wrongRecord.flagged = repeatZero(wrongQuestions.size());
            wrongRecord.Retry = true;
            wrongRecord.Wrong = true;
            wrongRecord.Finish = false;
            wrongRecord.currentIndex = 0;
            wrongRecord.endTime = System.currentTimeMillis() + durationMs;
            // Lưu riêng vào TestRecord.wrongQuestions để giữ nguyên ExamInformation.questions cho làm lại toàn bộ đề.
            wrongRecord.wrongQuestions = serializeQuestions(wrongQuestions);
            upsertTestRecordSafely(wrongRecord);

            MAIN_HANDLER.post(onDone);
        });
    }


    // ==================== GỌI SERVER API & ĐỒNG BỘ ROOMDB ====================

    @NonNull
    public List<ReviewWrong> fetchWrongQuestionsFromServer(long attemptId) throws ApiException {
        TestReviewRemote remote = ApiClient.get().api().reviewTestAttempt(attemptId, "wrong").execute();
        if (remote == null) {
            throw new ApiException(ApiException.Kind.PARSE, 0, "Không đọc được danh sách câu sai.");
        }

        List<TestReviewRemote.Question> remoteQuestions = new ArrayList<>(remote.getQuestions());
        remoteQuestions.sort(Comparator.comparingInt(TestReviewRemote.Question::getQuestionOrder));

        List<ReviewWrong> result = new ArrayList<>(remoteQuestions.size());
        for (int i = 0; i < remoteQuestions.size(); i++) {
            TestReviewRemote.Question q = remoteQuestions.get(i);
            List<TestReviewRemote.Option> opts = new ArrayList<>(q.getOptions());
            opts.sort(Comparator.comparingInt(TestReviewRemote.Option::getOptionOrder));

            String[] optionTexts = new String[4];
            long[] optionIds = new long[4];
            String pickedText = null;
            String correctText = "";
            int correctIdx = -1;

            for (int j = 0; j < opts.size() && j < 4; j++) {
                TestReviewRemote.Option opt = opts.get(j);
                optionTexts[j] = opt.getContent();
                optionIds[j] = opt.getId();
                if (opt.isSelected()) {
                    pickedText = opt.getContent();
                }
                if (opt.isCorrect()) {
                    correctText = opt.getContent();
                    if (correctIdx < 0) {
                        correctIdx = j;
                    }
                }
            }

            int questionIdx = q.getQuestionOrder() > 0 ? q.getQuestionOrder() - 1 : i;
            result.add(new ReviewWrong(
                    questionIdx,
                    q.getQuestionId(),
                    q.getContent(),
                    pickedText,
                    correctText,
                    optionTexts,
                    optionIds,
                    correctIdx
            ));
        }
        return result;
    }

    @NonNull
    private List<ReviewWrong> buildLocalWrongList(long testId, long attemptId) {
        if (testDao == null) {
            return new ArrayList<>();
        }
        StudyYDb.ExamInformation exam = testDao.getExam(testId);
        StudyYDb.TestRecord record = attemptId > 0L
                ? testDao.getTestRecordByAttemptId(attemptId)
                : testDao.getLatestFinishedTestRecord(testId);

        List<Question> questions;
        if (record != null && record.Wrong) {
            questions = deserializeQuestions(record.wrongQuestions);
        } else if (exam != null) {
            questions = deserializeQuestions(exam.questions);
        } else {
            questions = new ArrayList<>();
        }

        if (record == null || questions.isEmpty()) {
            return new ArrayList<>();
        }

        String choices = record.userChoice != null ? record.userChoice : "";
        String answerKey = (exam != null && exam.answers != null && !record.Wrong) ? exam.answers : "";
        if (exam != null && !record.Wrong) {
            // Lúc làm bài câu/đáp án đã được xáo trộn; dựng lại đúng thứ tự đó để khớp userChoice.
            Shuffled shuffled = applyShuffle(exam, questions, answerKey, shuffleSeed(record));
            questions = shuffled.questions;
            answerKey = shuffled.answerKey;
        }
        List<ReviewWrong> result = new ArrayList<>();

        for (int i = 0; i < questions.size(); i++) {
            Question q = questions.get(i);
            int correctIdx = q.getCorrectOption();
            if (correctIdx < 0 && i < answerKey.length()) {
                correctIdx = choiceCharToIndex(answerKey.charAt(i));
            }
            if (correctIdx < 0) {
                continue;
            }
            char pickedChar = i < choices.length() ? choices.charAt(i) : '0';
            int pickedIdx = choiceCharToIndex(pickedChar);
            if (pickedIdx == correctIdx) {
                continue;
            }

            String[] optionTexts = new String[]{
                    q.getOption1(),
                    q.getOption2(),
                    q.getOption3(),
                    q.getOption4()
            };
            String pickedText = pickedIdx >= 0 ? q.getOptionText(pickedIdx) : null;
            String correctText = q.getOptionText(correctIdx);
            result.add(new ReviewWrong(
                    i,
                    q.getQuestionId(),
                    q.getContent() != null ? q.getContent() : "",
                    pickedText,
                    correctText != null ? correctText : "",
                    optionTexts,
                    q.getOptionIds(),
                    correctIdx
            ));
        }
        return result;
    }

    @NonNull
    private static String repeatZero(int count) {
        if (count <= 0) {
            return "";
        }
        StringBuilder sb = new StringBuilder(count);
        for (int i = 0; i < count; i++) {
            sb.append('0');
        }
        return sb.toString();
    }
}
