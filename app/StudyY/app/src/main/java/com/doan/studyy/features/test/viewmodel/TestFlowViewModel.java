package com.doan.studyy.features.test.viewmodel;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.network.Resource;
import com.doan.studyy.core.network.body.BulkQuestionsBody;
import com.doan.studyy.core.network.body.CreateTestBody;
import com.doan.studyy.data.model.TestAttemptMineRemote;
import com.doan.studyy.data.model.TestAttemptRemote;
import com.doan.studyy.data.model.TestDetailRemote;
import com.doan.studyy.data.model.TestPage;
import com.doan.studyy.data.model.TestReviewRemote;
import com.doan.studyy.data.model.TestSummaryRemote;
import com.doan.studyy.features.test.data.TestRemoteRepository;
import com.google.gson.JsonElement;

/**
 * ViewModel dùng chung cho các màn Luyện đề: mỗi Fragment tạo bản của riêng mình
 * và chỉ dùng các LiveData nó cần.
 */
public class TestFlowViewModel extends TestViewModel {

    private static final int PAGE_SIZE = 50;

    private final TestRemoteRepository repository = new TestRemoteRepository();

    private final MutableLiveData<Resource<TestPage<TestSummaryRemote>>> tests = new MutableLiveData<>();
    private final MutableLiveData<Resource<TestPage<TestAttemptMineRemote>>> attempts = new MutableLiveData<>();
    private final MutableLiveData<Resource<TestDetailRemote>> detail = new MutableLiveData<>();
    private final MutableLiveData<Resource<TestAttemptRemote>> started = new MutableLiveData<>();
    private final MutableLiveData<Resource<TestAttemptRemote>> submitted = new MutableLiveData<>();
    private final MutableLiveData<Resource<TestReviewRemote>> review = new MutableLiveData<>();
    private final MutableLiveData<Resource<TestSummaryRemote>> created = new MutableLiveData<>();
    private final MutableLiveData<Resource<JsonElement>> questionsAdded = new MutableLiveData<>();
    private final MutableLiveData<Resource<TestSummaryRemote>> published = new MutableLiveData<>();

    @NonNull
    public LiveData<Resource<TestPage<TestSummaryRemote>>> getTests() {
        return tests;
    }

    @NonNull
    public LiveData<Resource<TestPage<TestAttemptMineRemote>>> getAttempts() {
        return attempts;
    }

    @NonNull
    public LiveData<Resource<TestDetailRemote>> getDetail() {
        return detail;
    }

    @NonNull
    public LiveData<Resource<TestAttemptRemote>> getStarted() {
        return started;
    }

    @NonNull
    public LiveData<Resource<TestAttemptRemote>> getSubmitted() {
        return submitted;
    }

    @NonNull
    public LiveData<Resource<TestReviewRemote>> getReview() {
        return review;
    }

    @NonNull
    public LiveData<Resource<TestSummaryRemote>> getCreated() {
        return created;
    }

    @NonNull
    public LiveData<Resource<JsonElement>> getQuestionsAdded() {
        return questionsAdded;
    }

    @NonNull
    public LiveData<Resource<TestSummaryRemote>> getPublished() {
        return published;
    }

    public void loadExplore(@Nullable String query) {
        execute(repository.explore(query, 0, PAGE_SIZE), tests);
    }

    public void loadMine() {
        execute(repository.mine(0, PAGE_SIZE), tests);
    }

    public void loadCompleted() {
        execute(repository.completed(0, PAGE_SIZE), attempts);
    }

    public void loadDetail(long testId) {
        execute(repository.detail(testId), detail);
    }

    public void start(long testId) {
        execute(repository.start(testId), started);
    }

    /** Lưu đáp án ngầm: lỗi mạng chỉ báo qua {@link #getError()}, đáp án vẫn giữ ở máy. */
    public void saveAnswer(long attemptId, long questionId, long optionId) {
        executeQuietly(repository.saveAnswer(attemptId, questionId, optionId));
    }

    public void submit(long attemptId) {
        execute(repository.submit(attemptId), submitted);
    }

    public void loadReview(long attemptId, @NonNull String filter) {
        execute(repository.review(attemptId, filter), review);
    }

    public void create(@NonNull CreateTestBody body) {
        execute(repository.create(body), created);
    }

    public void addQuestions(long testId, @NonNull BulkQuestionsBody body) {
        execute(repository.addQuestions(testId, body), questionsAdded);
    }

    public void publish(long testId) {
        execute(repository.publish(testId), published);
    }

    // Bỏ kết quả đã xử lý để Fragment tạo lại view không chạy lại bước đó.
    public void clearStarted() {
        started.setValue(null);
    }

    public void clearSubmitted() {
        submitted.setValue(null);
    }

    public void clearCreated() {
        created.setValue(null);
    }

    public void clearQuestionsAdded() {
        questionsAdded.setValue(null);
    }

    public void clearPublished() {
        published.setValue(null);
    }
}
