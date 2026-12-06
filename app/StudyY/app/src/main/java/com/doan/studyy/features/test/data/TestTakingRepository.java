package com.doan.studyy.features.test.data;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.network.ApiCall;
import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.core.network.ApiException;
import com.doan.studyy.data.local.db.StudyYDb;
import com.doan.studyy.data.model.OwnerQuestionRemote;
import com.doan.studyy.data.model.TestAttemptRemote;
import com.doan.studyy.data.model.TestDetailRemote;
import com.doan.studyy.data.model.TestSummaryRemote;
import com.doan.studyy.features.test.data.model.Question;
import com.google.gson.JsonElement;

import java.time.Instant;
import java.util.Collections;
import java.util.List;

/** Nguồn dữ liệu cho màn làm bài kiểm tra: nạp phiên làm bài, lưu đáp án và nộp bài. */
public class TestTakingRepository extends TestRepository {

    // ==================== KHỞI TẠO BIẾN CLASS ====================

    /** Dữ liệu phiên làm bài đã được nạp từ RoomDB / server để đưa lên ViewModel. */
    public static final class SessionData {
        public final long testId;
        public final long attemptId;
        public final long tid;
        @NonNull public final String testTitle;
        @NonNull public final List<Question> questions;
        @NonNull public final String answerKey;
        @NonNull public final String userChoice;
        @NonNull public final String flagged;
        public final int currentIndex;
        public final long endTimeMs;
        public final long durationSeconds;
        public final boolean retryWrong;
        public final boolean readOnly;

        public SessionData(
                long testId,
                long attemptId,
                long tid,
                @NonNull String testTitle,
                @NonNull List<Question> questions,
                @NonNull String answerKey,
                @NonNull String userChoice,
                @NonNull String flagged,
                int currentIndex,
                long endTimeMs,
                long durationSeconds,
                boolean retryWrong,
                boolean readOnly
        ) {
            this.testId = testId;
            this.attemptId = attemptId;
            this.tid = tid;
            this.testTitle = testTitle;
            this.questions = questions;
            this.answerKey = answerKey;
            this.userChoice = userChoice;
            this.flagged = flagged;
            this.currentIndex = currentIndex;
            this.endTimeMs = endTimeMs;
            this.durationSeconds = durationSeconds;
            this.retryWrong = retryWrong;
            this.readOnly = readOnly;
        }
    }

    public TestTakingRepository() {
        super();
    }

    public TestTakingRepository(@NonNull Application context) {
        super(context);
    }


    // ==================== DỮ LIỆU CỤC BỘ (ROOMDB) ====================

    public boolean isRetry(int eid) {
        return testDao != null && testDao.isRetry(eid);
    }

    public boolean isWrong(int eid) {
        return testDao != null && testDao.isWrong(eid);
    }

    public void saveLocalProgress(
            long tid,
            @NonNull String userChoice,
            @NonNull String flagged,
            int currentIndex
    ) {
        if (testDao == null || tid <= 0L) {
            return;
        }
        DB_EXECUTOR.execute(() ->
                testDao.updateTestRecordProgress(tid, userChoice, flagged, currentIndex)
        );
    }

    public void saveLocalSubmissionResult(
            long testId,
            long attemptId,
            long tid,
            @NonNull String testTitle,
            int corrects,
            int wrongs,
            int totalQuestions,
            long elapsedSeconds,
            @NonNull String userChoice,
            @NonNull String flagged
    ) {
        if (testDao == null) {
            return;
        }
        long resolvedTid = ensureTestRecordForResult(
                testId,
                attemptId,
                tid,
                testTitle,
                totalQuestions,
                elapsedSeconds,
                userChoice,
                flagged
        );
        if (resolvedTid > 0L) {
            testDao.markTestRecordFinished(resolvedTid, userChoice, flagged);
        }
        StudyYDb.Result existing = attemptId > 0L ? testDao.getResultByAttemptId(attemptId) : null;
        StudyYDb.Result result = existing != null ? existing : new StudyYDb.Result();
        result.tid = resolvedTid;
        result.eid = testId;
        result.attemptId = attemptId;
        result.testTitle = testTitle;
        result.corrects = corrects;
        result.wrongs = wrongs;
        result.totalQuestions = totalQuestions;
        result.testTime = Math.max(0L, elapsedSeconds);
        result.closedReason = "USER_SUBMITTED";
        result.submittedAt = Instant.now().toString();
        upsertResultSafely(result);
    }

    private long ensureTestRecordForResult(
            long testId,
            long attemptId,
            long tid,
            @NonNull String testTitle,
            int totalQuestions,
            long elapsedSeconds,
            @NonNull String userChoice,
            @NonNull String flagged
    ) {
        if (testDao == null) {
            return 0L;
        }
        if (tid > 0L) {
            List<StudyYDb.TestRecord> existingRecords = testDao.getTestRecordsByExamId(testId);
            if (existingRecords != null) {
                for (StudyYDb.TestRecord rec : existingRecords) {
                    if (rec.tid == tid) {
                        return tid;
                    }
                }
            }
        }
        if (testDao.getExam(testId) == null) {
            StudyYDb.ExamInformation stubExam = new StudyYDb.ExamInformation();
            stubExam.eid = testId;
            stubExam.givenTitle = testTitle;
            stubExam.desc = "";
            stubExam.questionNum = Math.max(0, totalQuestions);
            stubExam.givenTime = Math.max(0L, elapsedSeconds);
            stubExam.status = TestSummaryRemote.PUBLISHED;
            stubExam.isOwner = false;
            stubExam.tabType = "";
            testDao.upsertExam(stubExam);
        }
        StudyYDb.TestRecord existingByAttempt = attemptId > 0L
                ? testDao.getTestRecordByAttemptId(attemptId)
                : null;
        if (existingByAttempt != null) {
            return existingByAttempt.tid;
        }
        StudyYDb.TestRecord fallbackRecord = new StudyYDb.TestRecord();
        fallbackRecord.eid = testId;
        fallbackRecord.attemptId = Math.max(0L, attemptId);
        fallbackRecord.userChoice = userChoice;
        fallbackRecord.flagged = flagged;
        fallbackRecord.Retry = false;
        fallbackRecord.Wrong = (attemptId <= 0L);
        fallbackRecord.Finish = true;
        fallbackRecord.currentIndex = 0;
        fallbackRecord.endTime = 0L;
        return upsertTestRecordSafely(fallbackRecord);
    }


    // ==================== GỌI SERVER API & ĐỒNG BỘ ROOMDB ====================

    @NonNull
    public SessionData loadSession(
            long testId,
            long attemptId,
            boolean retryWrong,
            boolean readOnly,
            int startIndex
    ) throws ApiException {
        if (testDao == null) {
            throw new ApiException(ApiException.Kind.UNKNOWN, 0, "Không truy cập được dữ liệu cục bộ.");
        }

        StudyYDb.ExamInformation exam = testDao.getExam(testId);
        if (retryWrong) {
            StudyYDb.TestRecord record = testDao.getWrongRetryTestRecord(testId);
            if (record == null && readOnly) {
                record = testDao.getLatestFinishedTestRecord(testId);
            }
            List<Question> wrongList = deserializeQuestions(record != null ? record.wrongQuestions : null);
            if (wrongList.isEmpty() && exam != null) {
                wrongList = deserializeQuestions(exam.questions);
            }
            StringBuilder key = new StringBuilder(wrongList.size());
            for (Question q : wrongList) {
                key.append(indexToChoiceChar(q.getCorrectOption()));
            }
            int size = wrongList.size();
            String choices = normalizeFlags(record != null ? record.userChoice : null, size);
            String flags = normalizeFlags(record != null ? record.flagged : null, size);
            boolean effectiveReadOnly = readOnly || (record != null && record.Finish);
            int idx = resolveStartIndex(startIndex, record != null ? record.currentIndex : 0, size);
            long endMs = record != null ? record.endTime : 0L;
            long durationSec = exam != null && exam.givenTime > 0L ? exam.givenTime : Math.max(60L, size * 60L);
            String title = exam != null && exam.givenTitle != null ? exam.givenTitle : "";
            return new SessionData(
                    testId,
                    0L,
                    record != null ? record.tid : 0L,
                    title,
                    wrongList,
                    key.toString(),
                    choices,
                    flags,
                    idx,
                    endMs,
                    durationSec,
                    true,
                    effectiveReadOnly
            );
        }

        List<Question> questions = exam != null ? deserializeQuestions(exam.questions) : Collections.emptyList();
        if (exam == null || questions.isEmpty()) {
            exam = hydrateExamFromServer(testId, exam != null && exam.isOwner);
            questions = deserializeQuestions(exam.questions);
        }

        StudyYDb.TestRecord record = attemptId > 0L
                ? testDao.getTestRecordByAttemptId(attemptId)
                : testDao.getActiveTestRecord(testId);
        int size = questions.size();

        if (testId > 0L && !readOnly && attemptId <= 0L && (record == null || record.attemptId <= 0L)) {
            record = startOrResumeServerAttempt(testId, exam, record, size, startIndex);
        }

        if (record == null) {
            record = new StudyYDb.TestRecord();
            record.eid = testId;
            record.attemptId = Math.max(0L, attemptId);
            record.userChoice = normalizeFlags(null, size);
            record.flagged = normalizeFlags(null, size);
            record.Finish = readOnly;
            record.Retry = !readOnly;
            record.Wrong = false;
            record.currentIndex = Math.max(0, startIndex);
            record.endTime = (!readOnly && exam.givenTime > 0L)
                    ? System.currentTimeMillis() + exam.givenTime * 1000L
                    : 0L;
            record.tid = upsertTestRecordSafely(record);
        }

        boolean effectiveReadOnly = readOnly || record.Finish;
        String choices = normalizeFlags(record.userChoice, size);
        String flags = normalizeFlags(record.flagged, size);
        int idx = resolveStartIndex(startIndex, record.currentIndex, size);
        long endMs = record.endTime;
        if (!effectiveReadOnly && endMs <= 0L && exam.givenTime > 0L && record.attemptId <= 0L) {
            endMs = System.currentTimeMillis() + exam.givenTime * 1000L;
        }
        String answerKey = exam.answers != null ? exam.answers : "";
        String title = exam.givenTitle != null ? exam.givenTitle : "";
        // Xáo trộn câu/đáp án theo cài đặt của đề; seed cố định theo lượt làm nên mở lại vẫn khớp.
        Shuffled shuffled = applyShuffle(exam, questions, answerKey, shuffleSeed(record));
        questions = shuffled.questions;
        answerKey = shuffled.answerKey;
        return new SessionData(
                testId,
                record.attemptId,
                record.tid,
                title,
                questions,
                answerKey,
                choices,
                flags,
                idx,
                endMs,
                exam.givenTime,
                false,
                effectiveReadOnly
        );
    }

    @NonNull
    public ApiCall<JsonElement> saveAnswer(long attemptId, long questionId, long optionId) {
        return ApiClient.get().api().saveTestAnswer(attemptId, questionId, optionId);
    }

    @NonNull
    public ApiCall<JsonElement> clearAnswer(long attemptId, long questionId) {
        return ApiClient.get().api().clearTestAnswer(attemptId, questionId);
    }

    @NonNull
    public TestAttemptRemote submitAttemptToServer(
            long testId,
            long attemptId,
            long tid,
            @NonNull String testTitle,
            @NonNull String userChoice,
            @NonNull String flagged,
            long fallbackDurationSec
    ) throws ApiException {
        TestAttemptRemote remote;
        try {
            remote = ApiClient.get().api().submitTestAttempt(attemptId).execute();
        } catch (ApiException e) {
            if (e.getHttpStatus() == 409) {
                remote = ApiClient.get().api().testAttemptResult(attemptId).execute();
            } else {
                throw e;
            }
        }
        if (remote == null) {
            throw new ApiException(ApiException.Kind.PARSE, 0, "Không đọc được kết quả nộp bài.");
        }

        if (testDao != null) {
            long effectiveTestId = remote.getTestId() > 0L ? remote.getTestId() : testId;
            long startMs = parseIsoToEpochMs(remote.getStartedAt());
            long submitMs = parseIsoToEpochMs(remote.getSubmittedAt());
            long elapsedSec = (startMs > 0L && submitMs >= startMs)
                    ? Math.max(0L, (submitMs - startMs) / 1000L)
                    : Math.max(0L, fallbackDurationSec);
            long resolvedTid = ensureTestRecordForResult(
                    effectiveTestId,
                    attemptId,
                    tid,
                    testTitle,
                    remote.getTotalQuestions(),
                    elapsedSec,
                    userChoice,
                    flagged
            );
            if (resolvedTid > 0L) {
                testDao.markTestRecordFinished(resolvedTid, userChoice, flagged);
            }

            StudyYDb.Result existing = testDao.getResultByAttemptId(attemptId);
            StudyYDb.Result result = existing != null ? existing : new StudyYDb.Result();
            result.tid = resolvedTid;
            result.eid = effectiveTestId;
            result.attemptId = attemptId;
            result.testTitle = testTitle;
            result.corrects = remote.getCorrectCount();
            result.wrongs = remote.getWrongCount();
            result.totalQuestions = remote.getTotalQuestions();
            result.testTime = elapsedSec;
            result.closedReason = remote.getClosedReason();
            result.submittedAt = remote.getSubmittedAt();
            upsertResultSafely(result);
        }
        return remote;
    }

    @Nullable
    private StudyYDb.TestRecord startOrResumeServerAttempt(
            long testId,
            @NonNull StudyYDb.ExamInformation exam,
            @Nullable StudyYDb.TestRecord localRecord,
            int size,
            int startIndex
    ) throws ApiException {
        try {
            TestAttemptRemote remote = ApiClient.get().api().startTestAttempt(testId).execute();
            if (remote == null || remote.getAttemptId() <= 0L) {
                throw new ApiException(ApiException.Kind.PARSE, 0, "Không khởi tạo được lượt làm bài.");
            }
            long parsedEndMs = parseIsoToEpochMs(remote.getExpiresAt());
            if (parsedEndMs <= 0L && exam.givenTime > 0L) {
                parsedEndMs = System.currentTimeMillis() + exam.givenTime * 1000L;
            }
            StudyYDb.TestRecord existing = testDao != null
                    ? testDao.getTestRecordByAttemptId(remote.getAttemptId())
                    : null;
            if (existing != null
                    && !existing.Finish
                    && existing.userChoice != null
                    && existing.flagged != null
                    && existing.userChoice.length() == size
                    && existing.flagged.length() == size) {
                existing.expiresAt = remote.getExpiresAt();
                existing.endTime = parsedEndMs;
                existing.attemptNo = remote.getAttemptNo();
                existing.Retry = true;
                existing.Wrong = false;
                existing.Finish = false;
                existing.tid = upsertTestRecordSafely(existing);
                return existing;
            }

            StudyYDb.TestRecord target = existing != null
                    ? existing
                    : (localRecord != null ? localRecord : new StudyYDb.TestRecord());
            target.eid = testId;
            target.attemptId = remote.getAttemptId();
            target.attemptNo = remote.getAttemptNo();
            target.expiresAt = remote.getExpiresAt();
            target.endTime = parsedEndMs;
            target.userChoice = normalizeFlags(null, size);
            target.flagged = normalizeFlags(null, size);
            target.currentIndex = Math.max(0, startIndex);
            target.Retry = true;
            target.Wrong = false;
            target.Finish = false;
            target.tid = upsertTestRecordSafely(target);
            return target;
        } catch (ApiException e) {
            if ((e.getKind() == ApiException.Kind.NETWORK || e.getKind() == ApiException.Kind.TIMEOUT)
                    && size > 0) {
                return localRecord;
            }
            throw e;
        }
    }

    @NonNull
    private StudyYDb.ExamInformation hydrateExamFromServer(long testId, boolean isOwnerHint)
            throws ApiException {
        try {
            TestDetailRemote detail = ApiClient.get().api().publicTest(testId).execute();
            if (detail != null) {
                return cacheTestDetail(detail, isOwnerHint, null);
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
        return cacheOwnerTest(summary, ownerQuestions != null ? ownerQuestions : Collections.emptyList(), "MINE");
    }

    @NonNull
    private static String normalizeFlags(@Nullable String raw, int size) {
        StringBuilder sb = new StringBuilder(Math.max(0, size));
        for (int i = 0; i < size; i++) {
            if (raw != null && i < raw.length()) {
                sb.append(raw.charAt(i));
            } else {
                sb.append('0');
            }
        }
        return sb.toString();
    }

    private static int resolveStartIndex(int startIndex, int savedIndex, int size) {
        if (size <= 0) {
            return 0;
        }
        int candidate = startIndex >= 0 ? startIndex : savedIndex;
        return Math.max(0, Math.min(candidate, size - 1));
    }
}
