package com.doan.studyy.features.test.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.network.ApiException;
import com.doan.studyy.core.network.body.UpdateTestBody;
import com.doan.studyy.data.model.OwnerQuestionRemote;
import com.doan.studyy.data.model.TestSummaryRemote;
import com.doan.studyy.features.test.data.TestEditSettingsRepository;
import com.doan.studyy.features.test.data.TestRepository;
import com.doan.studyy.features.test.data.model.TestEdit;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * ViewModel màn "Chỉnh sửa cài đặt đề".
 * Hỗ trợ tải dữ liệu đề sở hữu, cập nhật (PATCH), xuất bản (POST /publish) và xóa (DELETE).
 */
public class TestEditSettingsViewModel extends TestViewModel {

    // ==================== KHỞI TẠO BIẾN CLASS ====================

    private static final ExecutorService ACTION_EXECUTOR = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "studyy-test-edit-settings");
        thread.setDaemon(true);
        return thread;
    });

    private final TestEditSettingsRepository repository;

    // dữ liệu cài đặt bài kiểm tra đang chỉnh sửa
    private final MutableLiveData<TestEdit> testEditData = new MutableLiveData<>();
    private final MutableLiveData<Boolean> actionLoading = new MutableLiveData<>(false);
    private final MutableLiveData<String> actionError = new MutableLiveData<>();
    private final MutableLiveData<Boolean> saveSuccessEvent = new MutableLiveData<>();
    private final MutableLiveData<TestSummaryRemote> publishSuccessEvent = new MutableLiveData<>();
    private final MutableLiveData<Boolean> deleteSuccessEvent = new MutableLiveData<>();

    private long currentTestId = 0L;

    public TestEditSettingsViewModel(@NonNull Application application) {
        super(application);
        repository = new TestEditSettingsRepository(application);
    }


    // ==================== QUẢN LÝ CÀI ĐẶT CHỈNH SỬA ĐỀ ====================

    @NonNull
    public LiveData<TestEdit> getTestEditData() {
        return testEditData;
    }

    public void setTestEditData(@Nullable TestEdit data) {
        testEditData.setValue(data);
    }

    @NonNull
    public LiveData<Boolean> getActionLoading() {
        return actionLoading;
    }

    @NonNull
    public LiveData<String> getActionError() {
        return actionError;
    }

    public void clearActionError() {
        actionError.setValue(null);
    }

    @NonNull
    public LiveData<Boolean> getSaveSuccessEvent() {
        return saveSuccessEvent;
    }

    public void clearSaveSuccessEvent() {
        saveSuccessEvent.setValue(null);
    }

    @NonNull
    public LiveData<TestSummaryRemote> getPublishSuccessEvent() {
        return publishSuccessEvent;
    }

    public void clearPublishSuccessEvent() {
        publishSuccessEvent.setValue(null);
    }

    @NonNull
    public LiveData<Boolean> getDeleteSuccessEvent() {
        return deleteSuccessEvent;
    }

    public void clearDeleteSuccessEvent() {
        deleteSuccessEvent.setValue(null);
    }


    // ==================== LẤY & LƯU DỮ LIỆU (ROOMDB & SERVER) ====================

    public void loadTestEditData() {
        if (currentTestId > 0L) {
            loadTestEditData(currentTestId);
        }
    }

    public void loadTestEditData(long testId) {
        if (testId <= 0L) {
            return;
        }
        currentTestId = testId;

        // 1. Nạp cache RoomDB trước
        repository.loadCachedTestEdit(testId, cached -> {
            if (cached != null && cached.getTestId() > 0L) {
                testEditData.setValue(cached);
            }
        });

        // 2. Đồng bộ từ server: GET /tests/{id} và GET /tests/{id}/questions
        ACTION_EXECUTOR.execute(() -> {
            try {
                TestSummaryRemote summary = repository.fetchOwnedTest(testId).execute();
                List<OwnerQuestionRemote> questions = repository.fetchOwnedQuestions(testId).execute();
                if (summary != null) {
                    TestEdit mapped = repository.cacheOwnerTestAndMap(
                            summary,
                            questions != null ? questions : Collections.emptyList()
                    );
                    testEditData.postValue(mapped);
                }
            } catch (ApiException e) {
                if (testEditData.getValue() == null) {
                    actionError.postValue(e.getUserMessage());
                }
            } catch (RuntimeException ignored) {
                // Giữ dữ liệu cache nếu mạng gặp sự cố
            }
        });
    }

    public void saveSettings(
            String title,
            String duration,
            String description,
            String firstQuestion,
            boolean shuffleQuestions,
            boolean shuffleAnswers,
            boolean showResults
    ) {
        saveSettings(currentTestId, title, duration, description, firstQuestion,
                shuffleQuestions, shuffleAnswers, showResults);
    }

    public void saveSettings(
            long testId,
            @NonNull String title,
            @NonNull String duration,
            @NonNull String description,
            @Nullable String firstQuestion,
            boolean shuffleQuestions,
            boolean shuffleAnswers,
            boolean showResults
    ) {
        if (testId <= 0L || Boolean.TRUE.equals(actionLoading.getValue())) {
            return;
        }
        actionLoading.setValue(true);
        int minutes = parsePositiveInt(duration);
        int durationSeconds = TestRepository.minutesToDurationSeconds(minutes);

        ACTION_EXECUTOR.execute(() -> {
            try {
                TestSummaryRemote updated = repository.updateTest(
                        testId,
                        new UpdateTestBody(title.trim(), description.trim(), durationSeconds,
                                shuffleQuestions, shuffleAnswers, showResults)
                ).execute();
                TestEdit prev = testEditData.getValue();
                if (updated != null) {
                    testEditData.postValue(new TestEdit(
                            updated.getId(),
                            updated.getTitle(),
                            TestRepository.durationSecondsToMinutes(updated.getDurationSeconds()),
                            updated.getDescription(),
                            prev != null ? prev.getFirstQuestionTitle() : (firstQuestion != null ? firstQuestion : ""),
                            updated.getQuestionCount(),
                            shuffleQuestions,
                            shuffleAnswers,
                            showResults,
                            updated.getStatus(),
                            updated.getCode()
                    ));
                }
                actionLoading.postValue(false);
                saveSuccessEvent.postValue(true);
            } catch (ApiException e) {
                actionLoading.postValue(false);
                actionError.postValue(e.getUserMessage());
            } catch (RuntimeException e) {
                actionLoading.postValue(false);
                actionError.postValue("Không thể lưu thay đổi bài kiểm tra.");
            }
        });
    }

    /**
     * Lưu thay đổi nếu người dùng đã sửa trường thông tin, sau đó gọi POST /tests/{id}/publish.
     */
    public void publishTest(
            long testId,
            @NonNull String title,
            @NonNull String duration,
            @NonNull String description,
            boolean shuffleQuestions,
            boolean shuffleAnswers,
            boolean showResults
    ) {
        if (testId <= 0L || Boolean.TRUE.equals(actionLoading.getValue())) {
            return;
        }
        actionLoading.setValue(true);
        int minutes = parsePositiveInt(duration);
        int durationSeconds = TestRepository.minutesToDurationSeconds(minutes);

        ACTION_EXECUTOR.execute(() -> {
            try {
                // Luôn gửi cài đặt hiện tại (các tùy chọn câu hỏi) trước khi xuất bản.
                repository.updateTest(
                        testId,
                        new UpdateTestBody(title.trim(), description.trim(), durationSeconds,
                                shuffleQuestions, shuffleAnswers, showResults)
                ).execute();
                TestSummaryRemote published = repository.publishTest(testId).execute();
                actionLoading.postValue(false);
                if (published != null) {
                    publishSuccessEvent.postValue(published);
                } else {
                    actionError.postValue("Không thể xuất bản bài kiểm tra.");
                }
            } catch (ApiException e) {
                actionLoading.postValue(false);
                actionError.postValue(e.getUserMessage());
            } catch (RuntimeException e) {
                actionLoading.postValue(false);
                actionError.postValue("Không thể xuất bản bài kiểm tra.");
            }
        });
    }

    /**
     * Xóa bài kiểm tra trên server (DELETE /tests/{id}) và xóa bản ghi tương ứng khỏi RoomDB.
     */
    public void deleteTest(long testId) {
        if (testId <= 0L || Boolean.TRUE.equals(actionLoading.getValue())) {
            return;
        }
        actionLoading.setValue(true);
        ACTION_EXECUTOR.execute(() -> {
            try {
                repository.deleteTest(testId).execute();
                actionLoading.postValue(false);
                deleteSuccessEvent.postValue(true);
            } catch (ApiException e) {
                actionLoading.postValue(false);
                actionError.postValue(e.getUserMessage());
            } catch (RuntimeException e) {
                actionLoading.postValue(false);
                actionError.postValue("Không thể xóa bài kiểm tra.");
            }
        });
    }

    private static int parsePositiveInt(@Nullable String raw) {
        if (raw == null) {
            return 1;
        }
        try {
            return Math.max(1, Integer.parseInt(raw.trim()));
        } catch (NumberFormatException ignored) {
            return 1;
        }
    }

    @NonNull
    private static String safe(@Nullable String s) {
        return s == null ? "" : s.trim();
    }
}
