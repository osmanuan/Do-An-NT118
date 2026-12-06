package com.doan.studyy.features.test.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.network.ApiException;
import com.doan.studyy.core.network.body.BulkQuestionsBody;
import com.doan.studyy.core.network.body.CreateTestBody;
import com.doan.studyy.core.network.body.UpdateTestBody;
import com.doan.studyy.data.model.OwnerQuestionRemote;
import com.doan.studyy.data.model.TestSummaryRemote;
import com.doan.studyy.features.test.data.TestRepository;
import com.doan.studyy.features.test.data.TestSettingsRepository;
import com.doan.studyy.features.test.data.model.TestSetting;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * ViewModel màn "Cài đặt đề".
 * Lưu đề ở trạng thái DRAFT (POST /tests hoặc PATCH /tests/{id} + POST /tests/{id}/questions/bulk),
 * giữ lại createdTestId khi gặp lỗi giữa chừng để tránh tạo đề nháp trùng lặp.
 */
public class TestSettingsViewModel extends TestViewModel {

    // ==================== KHỞI TẠO BIẾN CLASS ====================

    public static final int TARGET_EDIT_SETTINGS = 1;
    public static final int TARGET_DETAILS_DRAFT = 2;

    public static final class NavigationOutcome {
        public final long testId;
        public final int target;

        public NavigationOutcome(long testId, int target) {
            this.testId = testId;
            this.target = target;
        }
    }

    private static final ExecutorService SAVE_EXECUTOR = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "studyy-test-settings-save");
        thread.setDaemon(true);
        return thread;
    });

    private final TestSettingsRepository repository;

    // cấu hình cài đặt bài kiểm tra hiện tại
    private final MutableLiveData<TestSetting> testSettingLiveData = new MutableLiveData<>();
    private final MutableLiveData<Integer> stagedQuestionCount = new MutableLiveData<>(0);
    private final MutableLiveData<Boolean> savingState = new MutableLiveData<>(false);
    private final MutableLiveData<String> saveError = new MutableLiveData<>();
    private final MutableLiveData<NavigationOutcome> navigationOutcome = new MutableLiveData<>();
    private final MutableLiveData<Long> createdTestIdLiveData = new MutableLiveData<>();

    // Lưu ID đề thi vừa tạo để lần thử lại / quay lại tiếp theo dùng PATCH thay vì POST trùng
    private volatile long createdTestId = 0L;

    public TestSettingsViewModel(@NonNull Application application) {
        super(application);
        repository = new TestSettingsRepository(application);
    }


    // ==================== QUẢN LÝ CÀI ĐẶT BÀI KIỂM TRA ====================

    @NonNull
    public LiveData<TestSetting> getTestSettingLiveData() {
        return testSettingLiveData;
    }

    @NonNull
    public LiveData<Integer> getStagedQuestionCount() {
        return stagedQuestionCount;
    }

    @NonNull
    public LiveData<Boolean> getSavingState() {
        return savingState;
    }

    @NonNull
    public LiveData<String> getSaveError() {
        return saveError;
    }

    public void clearSaveError() {
        saveError.setValue(null);
    }

    @NonNull
    public LiveData<NavigationOutcome> getNavigationOutcome() {
        return navigationOutcome;
    }

    public void clearNavigationOutcome() {
        navigationOutcome.setValue(null);
    }

    public void initTestId(long bundleTestId) {
        if (createdTestId <= 0L && bundleTestId > 0L) {
            createdTestId = bundleTestId;
        }
    }

    public long getCreatedTestId() {
        return createdTestId;
    }

    @NonNull
    public LiveData<Long> getCreatedTestIdLiveData() {
        return createdTestIdLiveData;
    }


    // ==================== LƯU & GỬI DỮ LIỆU (ROOMDB & SERVER) ====================

    public void loadStagedInfo() {
        long effectiveId = createdTestId;
        repository.loadStagedQuestionCount(effectiveId, stagedQuestionCount::setValue);
        if (effectiveId > 0L && testSettingLiveData.getValue() == null) {
            repository.loadCachedSetting(effectiveId, setting -> {
                if (setting != null && testSettingLiveData.getValue() == null) {
                    testSettingLiveData.setValue(setting);
                }
            });
        }
    }

    public void saveTestSettings(@NonNull TestSetting setting) {
        saveDraftAndProceed(setting, TARGET_DETAILS_DRAFT);
    }

    /**
     * Lưu đề thi ở trạng thái DRAFT (tạo mới hoặc PATCH nếu đã có createdTestId),
     * sau đó tải lên các câu hỏi nháp ở LOCAL_DRAFT_EID (nếu có) rồi điều hướng.
     */
    public void saveDraftAndProceed(@NonNull TestSetting setting, int targetDestination) {
        if (Boolean.TRUE.equals(savingState.getValue())) {
            return;
        }
        testSettingLiveData.setValue(setting);
        savingState.setValue(true);

        final String name = setting.getTestName() != null ? setting.getTestName().trim() : "";
        final String desc = setting.getDescription() != null ? setting.getDescription().trim() : "";
        final int minutes = parsePositiveInt(setting.getDuration());
        final int durationSeconds = TestRepository.minutesToDurationSeconds(minutes);

        SAVE_EXECUTOR.execute(() -> {
            try {
                TestSummaryRemote summary;
                if (createdTestId <= 0L) {
                    summary = repository.createDraftTest(
                            new CreateTestBody(name, desc, durationSeconds,
                                    setting.isShuffleQuestions(), setting.isShuffleAnswers(),
                                    setting.isShowResults())
                    ).execute();
                    if (summary == null || summary.getId() <= 0L) {
                        throw new IllegalStateException("Không nhận được mã đề thi từ máy chủ");
                    }
                    createdTestId = summary.getId();
                    createdTestIdLiveData.postValue(createdTestId);
                } else {
                    summary = repository.updateDraftTest(
                            createdTestId,
                            new UpdateTestBody(name, desc, durationSeconds,
                                    setting.isShuffleQuestions(), setting.isShuffleAnswers(),
                                    setting.isShowResults())
                    ).execute();
                }

                long effectiveId = createdTestId;
                BulkQuestionsBody stagedBody = repository.loadLocalDraftBulkBodySync();
                if (stagedBody != null && !stagedBody.isEmpty()) {
                    repository.uploadDraftQuestionsBulk(effectiveId, stagedBody).execute();
                    repository.clearLocalDraftSync();
                    List<OwnerQuestionRemote> allQuestions =
                            repository.fetchOwnedQuestions(effectiveId).execute();
                    if (summary != null && allQuestions != null) {
                        repository.cacheDraftWithQuestions(summary, allQuestions);
                    }
                }

                savingState.postValue(false);
                navigationOutcome.postValue(new NavigationOutcome(effectiveId, targetDestination));
            } catch (ApiException e) {
                savingState.postValue(false);
                saveError.postValue(e.getUserMessage());
            } catch (RuntimeException e) {
                savingState.postValue(false);
                saveError.postValue("Không thể lưu bản nháp bài kiểm tra. Vui lòng thử lại.");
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
}
