package com.doan.studyy.features.test.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.network.ApiCall;
import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.core.network.body.BulkQuestionsBody;
import com.doan.studyy.core.network.body.CreateTestBody;
import com.doan.studyy.data.model.TestAttemptMineRemote;
import com.doan.studyy.data.model.TestAttemptRemote;
import com.doan.studyy.data.model.TestDetailRemote;
import com.doan.studyy.data.model.TestPage;
import com.doan.studyy.data.model.TestReviewRemote;
import com.doan.studyy.data.model.TestSummaryRemote;
import com.google.gson.JsonElement;

/** Nguồn dữ liệu Luyện đề: gọi Test service qua gateway ({@code /tests}, {@code /attempts}, {@code /public/tests}). */
public class TestRemoteRepository extends TestRepository {

    public TestRemoteRepository() {
        super();
    }

    @NonNull
    public ApiCall<TestPage<TestSummaryRemote>> explore(@Nullable String query, int page, int size) {
        return ApiClient.get().api().publicTests(query, page, size);
    }

    @NonNull
    public ApiCall<TestPage<TestSummaryRemote>> mine(int page, int size) {
        return ApiClient.get().api().myTests(null, page, size);
    }

    @NonNull
    public ApiCall<TestPage<TestAttemptMineRemote>> completed(int page, int size) {
        return ApiClient.get().api().myTestAttempts(page, size);
    }

    @NonNull
    public ApiCall<TestDetailRemote> detail(long testId) {
        return ApiClient.get().api().publicTest(testId);
    }

    @NonNull
    public ApiCall<TestAttemptRemote> start(long testId) {
        return ApiClient.get().api().startTestAttempt(testId);
    }

    @NonNull
    public ApiCall<JsonElement> saveAnswer(long attemptId, long questionId, long optionId) {
        return ApiClient.get().api().saveTestAnswer(attemptId, questionId, optionId);
    }

    @NonNull
    public ApiCall<TestAttemptRemote> submit(long attemptId) {
        return ApiClient.get().api().submitTestAttempt(attemptId);
    }

    @NonNull
    public ApiCall<TestReviewRemote> review(long attemptId, @NonNull String filter) {
        return ApiClient.get().api().reviewTestAttempt(attemptId, filter);
    }

    @NonNull
    public ApiCall<TestSummaryRemote> create(@NonNull CreateTestBody body) {
        return ApiClient.get().api().createTest(body);
    }

    @NonNull
    public ApiCall<JsonElement> addQuestions(long testId, @NonNull BulkQuestionsBody body) {
        return ApiClient.get().api().addQuestionsBulk(testId, body);
    }

    @NonNull
    public ApiCall<TestSummaryRemote> publish(long testId) {
        return ApiClient.get().api().publishTest(testId);
    }
}
