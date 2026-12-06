package com.doan.studyy.features.test.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.network.ApiException;
import com.doan.studyy.data.local.db.StudyYDb;
import com.doan.studyy.features.test.data.TestResultsRepository;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** ViewModel cho màn kết quả bài kiểm tra: hiển thị thống kê và xử lý làm lại đề. */
public class TestResultsViewModel extends TestViewModel {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    private static final ExecutorService NETWORK_EXECUTOR = Executors.newCachedThreadPool(r -> {
        Thread thread = new Thread(r, "studyy-test-results");
        thread.setDaemon(true);
        return thread;
    });

    private final TestResultsRepository repository;

    // LiveData chứa phần trăm điểm số
    private final MutableLiveData<String> scorePercentage = new MutableLiveData<>();
    // LiveData chứa chuỗi hiển thị thống kê câu đúng
    private final MutableLiveData<String> correctStats = new MutableLiveData<>();
    // LiveData chứa chuỗi hiển thị thống kê câu sai
    private final MutableLiveData<String> incorrectStats = new MutableLiveData<>();
    // LiveData chứa chuỗi hiển thị thời gian làm bài
    private final MutableLiveData<String> durationStats = new MutableLiveData<>();

    // false khi chủ đề tắt "Hiện kết quả sau khi nộp": ẩn nút xem câu sai / câu đánh dấu
    private final MutableLiveData<Boolean> showResults = new MutableLiveData<>(true);

    private final MutableLiveData<String> actionError = new MutableLiveData<>();

    private long testId;
    private long attemptId;
    private volatile boolean cleared;

    public TestResultsViewModel(@NonNull Application application) {
        super(application);
        repository = new TestResultsRepository(application);
    }

    @Override
    protected void onCleared() {
        cleared = true;
        super.onCleared();
    }


    // ==================== QUẢN LÝ THỐNG KÊ KẾT QUẢ ====================

    /** Trả về LiveData chứa chuỗi phần trăm điểm số tổng. */
    public LiveData<String> getScorePercentage() {
        return scorePercentage;
    }

    /** Trả về LiveData chứa chuỗi thống kê số câu đúng. */
    public LiveData<String> getCorrectStats() {
        return correctStats;
    }

    /** Trả về LiveData chứa chuỗi thống kê số câu sai. */
    public LiveData<String> getIncorrectStats() {
        return incorrectStats;
    }

    /** Trả về LiveData chứa chuỗi thống kê thời gian làm bài. */
    public LiveData<String> getDurationStats() {
        return durationStats;
    }

    @NonNull
    public LiveData<String> getActionError() {
        return actionError;
    }

    public void clearActionError() {
        actionError.setValue(null);
    }

    /**
     * Tính toán và chuẩn hóa dữ liệu thành các chuỗi hiển thị.
     * Dữ liệu nhận được gồm: số câu đúng, số câu sai, tổng số câu và thời gian làm bài (giây).
     */
    public void processTestResults(int correctCount, int incorrectCount, int totalQuestions, int durationInSeconds) {
        int safeDuration = Math.max(0, durationInSeconds);
        String formattedString;

        // Tính phần trăm câu đúng
        int correctPercentage = totalQuestions > 0 ? Math.round(correctCount * 100f / totalQuestions) : 0;
        formattedString = correctPercentage + "%";
        scorePercentage.setValue(formattedString);

        // Chuẩn hóa chuỗi số câu đúng: "số câu đúng / tổng số câu · %"
        formattedString = correctCount + " / " + totalQuestions + " câu · " + correctPercentage + "%";
        correctStats.setValue(formattedString);

        // Tính phần trăm câu sai
        int incorrectPercentage = totalQuestions > 0 ? Math.round(incorrectCount * 100f / totalQuestions) : 0;

        // Chuẩn hóa chuỗi số câu sai: "số câu sai / tổng số câu · %"
        formattedString = incorrectCount + " / " + totalQuestions + " câu · " + incorrectPercentage + "%";
        incorrectStats.setValue(formattedString);

        // Chuyển đổi thời gian từ giây sang phút và giây
        int minutes = safeDuration / 60;
        int seconds = safeDuration % 60;

        // Chuẩn hóa chuỗi thời gian: "số phút phút số giây giây"
        formattedString = minutes + " phút " + seconds + " giây";
        durationStats.setValue(formattedString);
    }

    private void applyResult(@NonNull StudyYDb.Result result) {
        processTestResults(
                result.corrects,
                result.wrongs,
                result.totalQuestions,
                (int) Math.max(0L, result.testTime)
        );
    }


    // ==================== LẤY & LƯU DỮ LIỆU (ROOMDB & SERVER) ====================

    public void loadTestResults(boolean isFromTestTaking) {
        loadTestResults(testId, attemptId);
    }

    @NonNull
    public LiveData<Boolean> getShowResults() {
        return showResults;
    }

    public void loadTestResults(long testId, long attemptId) {
        this.testId = testId;
        this.attemptId = attemptId;

        repository.loadShowResults(testId, show -> {
            if (!cleared) {
                showResults.setValue(show);
            }
        });

        repository.loadCachedResult(testId, attemptId, cached -> {
            if (!cleared && cached != null) {
                applyResult(cached);
            }
        });

        if (attemptId > 0L) {
            NETWORK_EXECUTOR.execute(() -> {
                try {
                    StudyYDb.Result synced = repository.syncAttemptResult(testId, attemptId);
                    if (!cleared) {
                        new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                            if (!cleared) {
                                applyResult(synced);
                            }
                        });
                    }
                } catch (ApiException e) {
                    if (!cleared) {
                        actionError.postValue(e.getUserMessage());
                    }
                } catch (RuntimeException e) {
                    if (!cleared) {
                        actionError.postValue("Không tải được kết quả từ máy chủ.");
                    }
                }
            });
        }
    }
}
