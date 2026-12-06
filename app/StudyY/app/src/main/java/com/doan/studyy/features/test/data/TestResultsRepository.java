package com.doan.studyy.features.test.data;

import android.app.Application;

import androidx.annotation.NonNull;

import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.core.network.ApiException;
import com.doan.studyy.data.local.db.StudyYDb;
import com.doan.studyy.data.model.OwnerQuestionRemote;
import com.doan.studyy.data.model.TestAttemptRemote;
import com.doan.studyy.data.model.TestDetailRemote;
import com.doan.studyy.data.model.TestSummaryRemote;
import com.doan.studyy.features.test.data.model.Question;

import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/** Nguồn dữ liệu cho màn kết quả bài kiểm tra: đọc/đồng bộ kết quả và chuẩn bị làm lại bài. */
public class TestResultsRepository extends TestRepository {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    public TestResultsRepository() {
        super();
    }

    public TestResultsRepository(@NonNull Application application) {
        super(application);
    }


    // ==================== DỮ LIỆU CỤC BỘ (ROOMDB) ====================

    public void loadCachedResult(
            long testId,
            long attemptId,
            @NonNull Consumer<StudyYDb.Result> callback
    ) {
        if (testDao == null) {
            MAIN_HANDLER.post(() -> callback.accept(null));
            return;
        }
        DB_EXECUTOR.execute(() -> {
            StudyYDb.Result result = attemptId > 0L
                    ? testDao.getResultByAttemptId(attemptId)
                    : testDao.getLatestResultByExamId(testId);
            MAIN_HANDLER.post(() -> callback.accept(result));
        });
    }


    /** Đề có cho xem đáp án/câu sai sau khi nộp không (mặc định có). */
    public void loadShowResults(long testId, @NonNull Consumer<Boolean> callback) {
        if (testDao == null) {
            MAIN_HANDLER.post(() -> callback.accept(true));
            return;
        }
        DB_EXECUTOR.execute(() -> {
            StudyYDb.ExamInformation exam = testDao.getExam(testId);
            boolean show = exam == null || exam.showResults;
            MAIN_HANDLER.post(() -> callback.accept(show));
        });
    }

    // ==================== GỌI SERVER API & ĐỒNG BỘ ROOMDB ====================

    @NonNull
    public StudyYDb.Result syncAttemptResult(long testId, long attemptId) throws ApiException {
        TestAttemptRemote remote = ApiClient.get().api().testAttemptResult(attemptId).execute();
        if (remote == null) {
            throw new ApiException(ApiException.Kind.PARSE, 0, "Không đọc được kết quả bài kiểm tra.");
        }

        long effectiveTestId = remote.getTestId() > 0L ? remote.getTestId() : testId;
        long startMs = parseIsoToEpochMs(remote.getStartedAt());
        long submitMs = parseIsoToEpochMs(remote.getSubmittedAt());
        long durationSec = (startMs > 0L && submitMs >= startMs)
                ? Math.max(0L, (submitMs - startMs) / 1000L)
                : 0L;

        StudyYDb.Result result = new StudyYDb.Result();
        if (testDao != null) {
            StudyYDb.ExamInformation exam = testDao.getExam(effectiveTestId);
            if (exam == null) {
                exam = new StudyYDb.ExamInformation();
                exam.eid = effectiveTestId;
                exam.givenTitle = "";
                exam.desc = "";
                exam.questionNum = remote.getTotalQuestions();
                exam.status = TestSummaryRemote.PUBLISHED;
                exam.tabType = "";
                testDao.upsertExam(exam);
            }

            StudyYDb.TestRecord record = testDao.getTestRecordByAttemptId(attemptId);
            long tid;
            if (record == null) {
                StudyYDb.TestRecord stubRecord = new StudyYDb.TestRecord();
                stubRecord.eid = effectiveTestId;
                stubRecord.attemptId = attemptId;
                stubRecord.attemptNo = remote.getAttemptNo();
                stubRecord.userChoice = "";
                stubRecord.flagged = "";
                stubRecord.Finish = true;
                stubRecord.Retry = false;
                stubRecord.Wrong = false;
                tid = upsertTestRecordSafely(stubRecord);
            } else {
                tid = record.tid;
            }

            StudyYDb.Result existing = testDao.getResultByAttemptId(attemptId);
            if (existing != null) {
                result = existing;
            }
            result.tid = tid;
            result.eid = effectiveTestId;
            result.attemptId = attemptId;
            if (result.testTitle == null || result.testTitle.isEmpty()) {
                result.testTitle = exam.givenTitle != null ? exam.givenTitle : "";
            }
            result.corrects = remote.getCorrectCount();
            result.wrongs = remote.getWrongCount();
            result.totalQuestions = remote.getTotalQuestions();
            if (durationSec > 0L || result.testTime <= 0L) {
                result.testTime = durationSec;
            }
            result.closedReason = remote.getClosedReason();
            result.submittedAt = remote.getSubmittedAt();
            upsertResultSafely(result);
        } else {
            result.eid = effectiveTestId;
            result.attemptId = attemptId;
            result.corrects = remote.getCorrectCount();
            result.wrongs = remote.getWrongCount();
            result.totalQuestions = remote.getTotalQuestions();
            result.testTime = durationSec;
            result.closedReason = remote.getClosedReason();
            result.submittedAt = remote.getSubmittedAt();
        }
        return result;
    }

    public long prepareRetakeAttempt(long testId) throws ApiException {
        if (testDao != null) {
            StudyYDb.ExamInformation exam = testDao.getExam(testId);
            List<Question> cachedQuestions = exam != null
                    ? deserializeQuestions(exam.questions)
                    : Collections.emptyList();
            if (exam == null || cachedQuestions.isEmpty()) {
                hydrateExamForRetake(testId, exam != null && exam.isOwner);
            }
        }

        TestAttemptRemote remote = ApiClient.get().api().startTestAttempt(testId).execute();
        if (remote == null) {
            throw new ApiException(ApiException.Kind.PARSE, 0, "Không khởi tạo được lượt làm lại.");
        }

        if (testDao != null) {
            StudyYDb.ExamInformation exam = testDao.getExam(testId);
            int qCount = remote.getTotalQuestions() > 0
                    ? remote.getTotalQuestions()
                    : (exam != null ? exam.questionNum : 0);
            long parsedEndMs = parseIsoToEpochMs(remote.getExpiresAt());
            if (parsedEndMs <= 0L && exam != null && exam.givenTime > 0L) {
                parsedEndMs = System.currentTimeMillis() + exam.givenTime * 1000L;
            }

            StudyYDb.TestRecord existing = remote.getAttemptId() > 0L
                    ? testDao.getTestRecordByAttemptId(remote.getAttemptId())
                    : null;
            if (existing != null
                    && !existing.Finish
                    && existing.userChoice != null
                    && existing.flagged != null
                    && existing.userChoice.length() == qCount
                    && existing.flagged.length() == qCount) {
                existing.expiresAt = remote.getExpiresAt();
                existing.endTime = parsedEndMs;
                existing.attemptNo = remote.getAttemptNo();
                existing.Retry = true;
                existing.Wrong = false;
                existing.Finish = false;
                upsertTestRecordSafely(existing);
            } else {
                StudyYDb.TestRecord fresh = existing != null ? existing : new StudyYDb.TestRecord();
                fresh.eid = testId;
                fresh.attemptId = remote.getAttemptId();
                fresh.attemptNo = remote.getAttemptNo();
                fresh.expiresAt = remote.getExpiresAt();
                fresh.endTime = parsedEndMs;
                fresh.userChoice = repeatZero(qCount);
                fresh.flagged = repeatZero(qCount);
                fresh.currentIndex = 0;
                fresh.Retry = true;
                fresh.Wrong = false;
                fresh.Finish = false;
                upsertTestRecordSafely(fresh);
            }
        }
        return remote.getAttemptId();
    }

    private void hydrateExamForRetake(long testId, boolean isOwnerHint) throws ApiException {
        try {
            TestDetailRemote detail = ApiClient.get().api().publicTest(testId).execute();
            if (detail != null) {
                cacheTestDetail(detail, isOwnerHint, null);
                return;
            }
        } catch (ApiException e) {
            if (e.getKind() != ApiException.Kind.NOT_FOUND || !isOwnerHint) {
                throw e;
            }
        }
        TestSummaryRemote summary = ApiClient.get().api().ownedTest(testId).execute();
        List<OwnerQuestionRemote> ownerQuestions = ApiClient.get().api().ownedTestQuestions(testId).execute();
        if (summary == null) {
            throw new ApiException(ApiException.Kind.NOT_FOUND, 404, "Không tìm thấy bài kiểm tra.");
        }
        cacheOwnerTest(summary, ownerQuestions != null ? ownerQuestions : Collections.emptyList(), "MINE");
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
