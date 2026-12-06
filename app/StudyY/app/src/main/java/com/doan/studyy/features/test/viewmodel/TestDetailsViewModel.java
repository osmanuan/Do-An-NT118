package com.doan.studyy.features.test.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.network.ApiException;
import com.doan.studyy.data.local.db.StudyYDb;
import com.doan.studyy.features.test.data.TestBaseRepository;
import com.doan.studyy.features.test.data.TestDetailsRepository;
import com.doan.studyy.features.test.data.model.Question;
import com.doan.studyy.features.test.data.model.TestDetails;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** ViewModel cho màn chi tiết đề kiểm tra: tải thông tin đề, xuất bản nháp và bắt đầu lượt làm bài. */
public class TestDetailsViewModel extends TestViewModel {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    private static final ExecutorService NETWORK_EXECUTOR = Executors.newCachedThreadPool(r -> {
        Thread thread = new Thread(r, "studyy-test-details");
        thread.setDaemon(true);
        return thread;
    });

    private final TestDetailsRepository repository;
    private final TestBaseRepository baseRepository;
    private final MutableLiveData<List<Question>> questions = new MutableLiveData<>();
    private final MutableLiveData<List<StudyYDb.Result>> attempts = new MutableLiveData<>();
    private final MutableLiveData<Boolean> deleted = new MutableLiveData<>();

    // thông tin chi tiết của bài kiểm tra
    private final MutableLiveData<TestDetails> testDetails = new MutableLiveData<>();
    private final MutableLiveData<Boolean> actionInProgress = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> publishSuccess = new MutableLiveData<>(false);
    private final MutableLiveData<Long> startAttemptEvent = new MutableLiveData<>();
    private final MutableLiveData<String> actionError = new MutableLiveData<>();

    private long testId;
    private boolean isOwner;
    @Nullable
    private String statusHint;
    private volatile boolean cleared;

    public TestDetailsViewModel(@NonNull Application application) {
        super(application);
        repository = new TestDetailsRepository(application);
        baseRepository = new TestBaseRepository(application);
    }

    @Override
    protected void onCleared() {
        cleared = true;
        super.onCleared();
    }


    // ==================== QUẢN LÝ THÔNG TIN CHI TIẾT ĐỀ ====================

    public LiveData<TestDetails> getTestDetails() {
        return testDetails;
    }

    public void setTestDetails(TestDetails details) {
        testDetails.setValue(details);
    }

    @NonNull
    public LiveData<Boolean> getActionInProgress() {
        return actionInProgress;
    }

    @NonNull
    public LiveData<Boolean> getPublishSuccess() {
        return publishSuccess;
    }

    @NonNull
    public LiveData<Long> getStartAttemptEvent() {
        return startAttemptEvent;
    }

    @NonNull
    public LiveData<String> getActionError() {
        return actionError;
    }

    @NonNull
    public LiveData<List<Question>> getQuestions() {
        return questions;
    }

    @NonNull
    public LiveData<List<StudyYDb.Result>> getAttempts() {
        return attempts;
    }

    @NonNull
    public LiveData<Boolean> getDeleted() {
        return deleted;
    }

    /** Câu hỏi từ cache và lịch sử các lần làm (đồng bộ từ server rồi đọc lại). */
    public void loadExtras() {
        if (testId <= 0L) {
            return;
        }
        final long id = testId;
        repository.loadQuestions(id, list -> {
            if (!cleared) {
                questions.setValue(list);
            }
        });
        repository.loadAttempts(id, list -> {
            if (!cleared) {
                attempts.setValue(list);
            }
        });
        NETWORK_EXECUTOR.execute(() -> {
            try {
                baseRepository.syncCompletedTests(0, 100).execute();
            } catch (ApiException | RuntimeException ignored) {
                // Offline: giữ lịch sử đã có trong máy.
                return;
            }
            if (!cleared) {
                repository.loadAttempts(id, list -> {
                    if (!cleared) {
                        attempts.setValue(list);
                    }
                });
            }
        });
    }

    public void deleteTest() {
        if (testId <= 0L || Boolean.TRUE.equals(actionInProgress.getValue())) {
            return;
        }
        actionInProgress.setValue(true);
        NETWORK_EXECUTOR.execute(() -> {
            try {
                repository.deleteTest(testId);
                if (!cleared) {
                    deleted.postValue(true);
                }
            } catch (ApiException e) {
                if (!cleared) {
                    actionError.postValue(e.getUserMessage());
                }
            } catch (RuntimeException e) {
                if (!cleared) {
                    actionError.postValue("Không thể xóa bài kiểm tra.");
                }
            } finally {
                if (!cleared) {
                    actionInProgress.postValue(false);
                }
            }
        });
    }

    public void clearPublishSuccess() {
        publishSuccess.setValue(false);
    }

    public void clearStartAttemptEvent() {
        startAttemptEvent.setValue(null);
    }

    public void clearActionError() {
        actionError.setValue(null);
    }


    // ==================== LẤY & LƯU DỮ LIỆU (ROOMDB & SERVER) ====================

    public void loadTestDetails() {
        if (testId > 0L) {
            loadTestDetails(testId, isOwner, statusHint);
        }
    }

    public void loadTestDetails(long testId, boolean isOwner, @Nullable String statusHint) {
        this.testId = testId;
        this.isOwner = isOwner;
        this.statusHint = statusHint;
        if (testId <= 0L) {
            return;
        }

        // Hiển thị cache từ RoomDB trước khi đồng bộ server
        repository.loadCachedTestDetails(testId, cached -> {
            if (!cleared && cached != null) {
                testDetails.setValue(cached);
            }
        });

        NETWORK_EXECUTOR.execute(() -> {
            try {
                TestDetails synced = repository.fetchAndCacheDetails(testId, isOwner, statusHint);
                if (!cleared) {
                    this.statusHint = synced.getStatus();
                    testDetails.postValue(synced);
                }
            } catch (ApiException e) {
                if (!cleared) {
                    actionError.postValue(e.getUserMessage());
                }
            } catch (RuntimeException e) {
                if (!cleared) {
                    actionError.postValue("Không tải được thông tin bài kiểm tra.");
                }
            }
        });
    }

    public void publishTest() {
        if (testId <= 0L || Boolean.TRUE.equals(actionInProgress.getValue())) {
            return;
        }
        actionInProgress.setValue(true);
        NETWORK_EXECUTOR.execute(() -> {
            try {
                TestDetails updated = repository.publishAndReload(testId);
                if (!cleared) {
                    this.statusHint = updated.getStatus();
                    testDetails.postValue(updated);
                    publishSuccess.postValue(true);
                }
            } catch (ApiException e) {
                if (!cleared) {
                    actionError.postValue(e.getUserMessage());
                }
            } catch (RuntimeException e) {
                if (!cleared) {
                    actionError.postValue("Không thể xuất bản bộ kiểm tra.");
                }
            } finally {
                if (!cleared) {
                    actionInProgress.postValue(false);
                }
            }
        });
    }

    public void startNewTestSession() {
        if (testId <= 0L || Boolean.TRUE.equals(actionInProgress.getValue())) {
            return;
        }
        actionInProgress.setValue(true);
        NETWORK_EXECUTOR.execute(() -> {
            try {
                long attemptId = repository.startOrResumeAttempt(testId);
                if (!cleared) {
                    startAttemptEvent.postValue(attemptId);
                }
            } catch (ApiException e) {
                if (!cleared) {
                    actionError.postValue(e.getUserMessage());
                }
            } catch (RuntimeException e) {
                if (!cleared) {
                    actionError.postValue("Không thể bắt đầu lượt làm bài.");
                }
            } finally {
                if (!cleared) {
                    actionInProgress.postValue(false);
                }
            }
        });
    }
}
