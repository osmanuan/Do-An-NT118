package com.doan.studyy.features.test.data;

import android.app.Application;

import androidx.annotation.NonNull;

import com.doan.studyy.core.network.ApiCall;
import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.core.network.body.UpdateTestBody;
import com.doan.studyy.data.local.db.StudyYDb;
import com.doan.studyy.data.model.OwnerQuestionRemote;
import com.doan.studyy.data.model.TestSummaryRemote;
import com.doan.studyy.features.test.data.model.Question;
import com.doan.studyy.features.test.data.model.TestEdit;

import java.util.List;
import java.util.function.Consumer;

/**
 * Nguồn dữ liệu màn "Chỉnh sửa cài đặt đề".
 */
public class TestEditSettingsRepository extends TestRepository {

    // ==================== KHỞI TẠO BIẾN CLASS ====================

    public TestEditSettingsRepository() {
        super();
    }

    public TestEditSettingsRepository(@NonNull Application application) {
        super(application);
    }


    // ==================== DỮ LIỆU CỤC BỘ (ROOMDB) ====================

    public void loadCachedTestEdit(long testId, @NonNull Consumer<TestEdit> callback) {
        if (testDao == null || testId <= 0L) {
            MAIN_HANDLER.post(() -> callback.accept(null));
            return;
        }
        DB_EXECUTOR.execute(() -> {
            StudyYDb.ExamInformation exam = testDao.getExam(testId);
            TestEdit mapped = mapExamToTestEdit(exam);
            MAIN_HANDLER.post(() -> callback.accept(mapped));
        });
    }

    public void fetchTestEditData() {
        // Giữ lại cho tương thích; sử dụng loadCachedTestEdit(testId, ...) và fetchOwnedTest(...)
    }

    public void saveTestSettings(
            String title,
            String duration,
            String description,
            String firstQuestion,
            boolean shuffleQuestions,
            boolean shuffleAnswers,
            boolean showResults
    ) {
        // Giữ lại cho tương thích; sử dụng updateTest(testId, body)
    }

    @NonNull
    public static TestEdit mapExamToTestEdit(@androidx.annotation.Nullable StudyYDb.ExamInformation exam) {
        if (exam == null) {
            return new TestEdit(0L, "", 0, "", "", 0, false, false, false, TestSummaryRemote.DRAFT, null);
        }
        List<Question> questions = deserializeQuestions(exam.questions);
        String firstQuestionTitle = !questions.isEmpty() && questions.get(0).getContent() != null
                ? questions.get(0).getContent()
                : "";
        int count = Math.max(exam.questionNum, questions.size());
        int minutes = durationSecondsToMinutes((int) exam.givenTime);
        return new TestEdit(
                exam.eid,
                exam.givenTitle != null ? exam.givenTitle : "",
                minutes,
                exam.desc != null ? exam.desc : "",
                firstQuestionTitle,
                count,
                exam.shuffleQuestions,
                exam.shuffleAnswers,
                exam.showResults,
                exam.status,
                exam.code
        );
    }


    // ==================== GỌI SERVER API & ĐỒNG BỘ ROOMDB ====================

    @NonNull
    public ApiCall<TestSummaryRemote> fetchOwnedTest(long testId) {
        return ApiClient.get().api().ownedTest(testId)
                .andThen(summary -> {
                    if (summary != null) {
                        cacheTestSummary(summary, true, "MINE");
                    }
                });
    }

    @NonNull
    public ApiCall<List<OwnerQuestionRemote>> fetchOwnedQuestions(long testId) {
        return ApiClient.get().api().ownedTestQuestions(testId);
    }

    @NonNull
    public TestEdit cacheOwnerTestAndMap(
            @NonNull TestSummaryRemote summary,
            @NonNull List<OwnerQuestionRemote> questions
    ) {
        StudyYDb.ExamInformation entity = cacheOwnerTest(summary, questions, "MINE");
        return mapExamToTestEdit(entity);
    }

    @NonNull
    public ApiCall<TestSummaryRemote> updateTest(long testId, @NonNull UpdateTestBody body) {
        return ApiClient.get().api().updateTest(testId, body)
                .andThen(summary -> {
                    if (summary != null) {
                        cacheTestSummary(summary, true, "MINE");
                    }
                });
    }

    @NonNull
    public ApiCall<TestSummaryRemote> publishTest(long testId) {
        return ApiClient.get().api().publishTest(testId)
                .andThen(summary -> {
                    if (summary != null) {
                        StudyYDb.ExamInformation entity = cacheTestSummary(summary, true, "MINE,EXPLORE");
                        if (testDao != null) {
                            entity.status = TestSummaryRemote.PUBLISHED;
                            testDao.upsertExam(entity);
                        }
                    }
                });
    }

    @NonNull
    public ApiCall<Void> deleteTest(long testId) {
        return ApiClient.get().api().deleteTest(testId)
                .andThen(ignored -> {
                    if (testDao != null) {
                        testDao.deleteExamById(testId);
                    }
                });
    }
}
