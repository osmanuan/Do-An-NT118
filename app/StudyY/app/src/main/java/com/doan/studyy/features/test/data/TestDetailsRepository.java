package com.doan.studyy.features.test.data;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.core.network.ApiException;
import com.doan.studyy.data.local.db.StudyYDb;
import com.doan.studyy.data.model.OwnerQuestionRemote;
import com.doan.studyy.data.model.TestAttemptRemote;
import com.doan.studyy.data.model.TestDetailRemote;
import com.doan.studyy.data.model.TestSummaryRemote;
import com.doan.studyy.features.test.data.model.Question;
import com.doan.studyy.features.test.data.model.TestDetails;

import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/** Nguồn dữ liệu cho màn chi tiết đề kiểm tra: tải đề, xuất bản bản nháp và khởi tạo lượt làm bài. */
public class TestDetailsRepository extends TestRepository {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    public TestDetailsRepository() {
        super();
    }

    public TestDetailsRepository(@NonNull Application application) {
        super(application);
    }


    // ==================== DỮ LIỆU CỤC BỘ (ROOMDB) ====================

    public void loadCachedTestDetails(long testId, @NonNull Consumer<TestDetails> callback) {
        if (testDao == null || testId <= 0L) {
            MAIN_HANDLER.post(() -> callback.accept(null));
            return;
        }
        DB_EXECUTOR.execute(() -> {
            StudyYDb.ExamInformation exam = testDao.getExam(testId);
            TestDetails details = exam != null ? mapExamToDetails(exam) : null;
            MAIN_HANDLER.post(() -> callback.accept(details));
        });
    }


    // ==================== GỌI SERVER API & ĐỒNG BỘ ROOMDB ====================

    @NonNull
    public TestDetails fetchAndCacheDetails(
            long testId,
            boolean isOwner,
            @Nullable String statusHint
    ) throws ApiException {
        StudyYDb.ExamInformation existing = testDao != null ? testDao.getExam(testId) : null;
        boolean ownerKnown = isOwner || (existing != null && existing.isOwner);
        String effectiveStatus = statusHint != null ? statusHint : (existing != null ? existing.status : null);
        boolean preferOwner = ownerKnown && TestSummaryRemote.DRAFT.equalsIgnoreCase(effectiveStatus);

        if (preferOwner) {
            TestSummaryRemote summary = ApiClient.get().api().ownedTest(testId).execute();
            List<OwnerQuestionRemote> questions = ApiClient.get().api().ownedTestQuestions(testId).execute();
            if (summary == null) {
                throw new ApiException(ApiException.Kind.PARSE, 0, "Không đọc được thông tin đề thi.");
            }
            StudyYDb.ExamInformation cached = cacheOwnerTest(
                    summary,
                    questions != null ? questions : Collections.emptyList(),
                    "MINE"
            );
            return mapExamToDetails(cached);
        }

        try {
            TestDetailRemote detail = ApiClient.get().api().publicTest(testId).execute();
            if (detail == null) {
                throw new ApiException(ApiException.Kind.PARSE, 0, "Không đọc được thông tin đề thi.");
            }
            StudyYDb.ExamInformation cached = cacheTestDetail(detail, ownerKnown, null);
            return mapExamToDetails(cached);
        } catch (ApiException e) {
            if (e.getKind() == ApiException.Kind.NOT_FOUND && ownerKnown) {
                TestSummaryRemote summary = ApiClient.get().api().ownedTest(testId).execute();
                List<OwnerQuestionRemote> questions = ApiClient.get().api().ownedTestQuestions(testId).execute();
                if (summary == null) {
                    throw e;
                }
                StudyYDb.ExamInformation cached = cacheOwnerTest(
                        summary,
                        questions != null ? questions : Collections.emptyList(),
                        "MINE"
                );
                return mapExamToDetails(cached);
            }
            throw e;
        }
    }

    @NonNull
    public TestDetails publishAndReload(long testId) throws ApiException {
        TestSummaryRemote published = ApiClient.get().api().publishTest(testId).execute();
        if (published == null) {
            throw new ApiException(ApiException.Kind.PARSE, 0, "Không xuất bản được đề thi.");
        }
        StudyYDb.ExamInformation summaryEntity = cacheTestSummary(published, true, "MINE");
        try {
            TestDetailRemote detail = ApiClient.get().api().publicTest(testId).execute();
            if (detail != null) {
                return mapExamToDetails(cacheTestDetail(detail, true, "MINE"));
            }
        } catch (ApiException | RuntimeException ignored) {
            // Đề đã xuất bản thành công; dùng dữ liệu summary nếu không tải lại được public detail.
        }
        return mapExamToDetails(summaryEntity);
    }

    public long startOrResumeAttempt(long testId) throws ApiException {
        try {
            TestAttemptRemote remote = ApiClient.get().api().startTestAttempt(testId).execute();
            if (remote == null) {
                throw new ApiException(ApiException.Kind.PARSE, 0, "Không khởi tạo được lượt làm bài.");
            }
            persistOrResumeAttemptRecord(testId, remote);
            return remote.getAttemptId();
        } catch (ApiException e) {
            if ((e.getKind() == ApiException.Kind.NETWORK || e.getKind() == ApiException.Kind.TIMEOUT)
                    && testDao != null) {
                StudyYDb.TestRecord active = testDao.getActiveTestRecord(testId);
                if (active != null && active.endTime > System.currentTimeMillis()) {
                    return active.attemptId;
                }
            }
            throw e;
        }
    }

    private void persistOrResumeAttemptRecord(long testId, @NonNull TestAttemptRemote remote) {
        if (testDao == null) {
            return;
        }
        StudyYDb.ExamInformation exam = testDao.getExam(testId);
        int qCount = remote.getTotalQuestions() > 0
                ? remote.getTotalQuestions()
                : (exam != null ? exam.questionNum : 0);

        long parsedEndMs = parseIsoToEpochMs(remote.getExpiresAt());
        if (exam == null) {
            exam = new StudyYDb.ExamInformation();
            exam.eid = testId;
            exam.givenTitle = "Bài kiểm tra #" + testId;
            exam.desc = "";
            exam.questionNum = Math.max(0, qCount);
            exam.givenTime = parsedEndMs > System.currentTimeMillis()
                    ? Math.max(1L, (parsedEndMs - System.currentTimeMillis()) / 1000L)
                    : 60L;
            exam.status = TestSummaryRemote.PUBLISHED;
            exam.isOwner = false;
            exam.tabType = "";
            testDao.upsertExam(exam);
        }
        if (parsedEndMs <= 0L && exam.givenTime > 0L) {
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
            // Giữ nguyên tiến độ cục bộ khi backend trả về lại attempt IN_PROGRESS đang làm dở.
            existing.expiresAt = remote.getExpiresAt();
            existing.endTime = parsedEndMs;
            existing.attemptNo = remote.getAttemptNo();
            existing.Retry = true;
            existing.Wrong = false;
            existing.Finish = false;
            upsertTestRecordSafely(existing);
            return;
        }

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

    @NonNull
    private static TestDetails mapExamToDetails(@NonNull StudyYDb.ExamInformation exam) {
        return new TestDetails(
                exam.eid,
                exam.code,
                exam.givenTitle != null ? exam.givenTitle : "",
                exam.questionNum,
                (int) exam.givenTime,
                durationSecondsToMinutes((int) exam.givenTime),
                exam.desc != null ? exam.desc : "",
                exam.status,
                exam.isOwner
        );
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

    public void loadQuestions(long testId, @NonNull Consumer<List<Question>> callback) {
        if (testDao == null) {
            MAIN_HANDLER.post(() -> callback.accept(Collections.emptyList()));
            return;
        }
        DB_EXECUTOR.execute(() -> {
            StudyYDb.ExamInformation exam = testDao.getExam(testId);
            List<Question> out = exam != null ? deserializeQuestions(exam.questions) : Collections.emptyList();
            MAIN_HANDLER.post(() -> callback.accept(out));
        });
    }

    public void loadAttempts(long testId, @NonNull Consumer<List<StudyYDb.Result>> callback) {
        if (testDao == null) {
            MAIN_HANDLER.post(() -> callback.accept(Collections.emptyList()));
            return;
        }
        DB_EXECUTOR.execute(() -> {
            List<StudyYDb.Result> rows = testDao.getCompletedResultsByExamId(testId);
            List<StudyYDb.Result> out = rows != null ? rows : Collections.emptyList();
            MAIN_HANDLER.post(() -> callback.accept(out));
        });
    }

    /** DELETE /tests/{id}, rồi xoá bản ghi cục bộ. */
    public void deleteTest(long testId) throws ApiException {
        ApiClient.get().api().deleteTest(testId).execute();
        if (testDao != null) {
            testDao.deleteExamById(testId);
        }
    }

    public void fetchTestDetails() {
        // Giữ tương thích chữ ký cũ nếu được gọi trực tiếp.
    }
}
