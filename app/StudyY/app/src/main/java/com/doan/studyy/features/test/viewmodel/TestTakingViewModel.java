package com.doan.studyy.features.test.viewmodel;

import android.annotation.SuppressLint;
import android.app.Application;
import android.os.CountDownTimer;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.network.ApiException;
import com.doan.studyy.core.network.Resource;
import com.doan.studyy.data.model.TestAttemptRemote;
import com.doan.studyy.features.test.data.TestRepository;
import com.doan.studyy.features.test.data.TestTakingRepository;
import com.doan.studyy.features.test.data.model.Question;
import com.doan.studyy.features.test.tracking.TestTimeService;
import com.google.gson.JsonElement;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** ViewModel cho màn làm bài kiểm tra: điều hướng câu hỏi, đếm giờ, lưu đáp án và nộp bài. */
public class TestTakingViewModel extends TestViewModel {

    // ==================== KHỞI TẠO BIẾN CLASS ====================

    /** Sự kiện điều hướng sang màn kết quả sau khi nộp bài thành công. */
    public static final class SubmissionNav {
        public final long testId;
        public final long attemptId;

        public SubmissionNav(long testId, long attemptId) {
            this.testId = testId;
            this.attemptId = attemptId;
        }
    }

    private static final ExecutorService NETWORK_EXECUTOR = Executors.newCachedThreadPool(r -> {
        Thread thread = new Thread(r, "studyy-test-taking");
        thread.setDaemon(true);
        return thread;
    });

    private final TestTakingRepository repository;
    private long testId;
    private long attemptId;
    private long tid;
    private String testTitle = "";
    private long durationSeconds;
    private long sessionStartedAtMs;

    private boolean isRetry = false;
    private boolean isWrong = false;
    // ghi từ luồng nền, đọc từ main thread
    private volatile boolean isReadOnly = false;
    private boolean sessionLoaded = false;
    private volatile boolean submitting = false;
    private volatile boolean finished = false;
    private volatile boolean cleared = false;
    /** Câu muốn nhảy tới khi bài chưa tải xong; -1 = không có. */
    private int pendingIndex = -1;

    private String answer = "";
    private int correctScore = 0;
    private int incorrectScore = 0;

    // danh sách các câu hỏi
    private final MutableLiveData<List<Question>> questions = new MutableLiveData<>(new ArrayList<>());
    // câu hỏi hiện tại
    private final MutableLiveData<Question> question = new MutableLiveData<>();
    private final MutableLiveData<Integer> currentIndex = new MutableLiveData<>(0);
    private final MutableLiveData<String> formattedIndex = new MutableLiveData<>("0/0");

    // mốc thời gian kết thúc bài kiểm tra theo đồng hồ thực (milliseconds từ System.currentTimeMillis())
    private final MutableLiveData<Long> endTime = new MutableLiveData<>(0L);
    private final MutableLiveData<String> formattedTime = new MutableLiveData<>("00:00");
    private CountDownTimer countDownTimer;

    // lưu lựa chọn ('0', 'A'..'D') và đánh dấu ('0', '1') theo từng câu
    private final MutableLiveData<StringBuilder> userChoices = new MutableLiveData<>(new StringBuilder());
    private final MutableLiveData<StringBuilder> bookmarkedFlags = new MutableLiveData<>(new StringBuilder());

    private final MutableLiveData<Resource<JsonElement>> answerSaveState = new MutableLiveData<>();
    private final MutableLiveData<SubmissionNav> submittedNavigation = new MutableLiveData<>();
    private final MutableLiveData<Boolean> readOnlyMode = new MutableLiveData<>(false);
    private final MutableLiveData<String> actionError = new MutableLiveData<>();

    public TestTakingViewModel(@NonNull Application application) {
        super(application);
        repository = new TestTakingRepository(application);
        // Không gọi startTimer() trong constructor trước khi loadSession() nạp xong endTime.
    }

    // gán dữ liệu gốc cho các trường cần thiết
    private void assignValue(int size) {
        StringBuilder flags = new StringBuilder(Math.max(0, size));
        StringBuilder choices = new StringBuilder(Math.max(0, size));
        for (int i = 0; i < size; ++i) {
            flags.append('0');
            choices.append('0');
        }
        bookmarkedFlags.setValue(flags);
        userChoices.setValue(choices);
    }


    // ==================== QUẢN LÝ CÂU HỎI, INDEX & ĐIỀU HƯỚNG ====================

    // gửi dữ liệu lên ui để cập nhập
    public LiveData<Question> getQuestion() {
        return question;
    }

    public LiveData<String> getCurrentIndex() {
        return formattedIndex;
    }

    public LiveData<Integer> getRawCurrentIndex() {
        return currentIndex;
    }

    @NonNull
    public LiveData<Resource<JsonElement>> getAnswerSaveState() {
        return answerSaveState;
    }

    @NonNull
    public LiveData<SubmissionNav> getSubmittedNavigation() {
        return submittedNavigation;
    }

    @NonNull
    public LiveData<Boolean> getReadOnlyMode() {
        return readOnlyMode;
    }

    @NonNull
    public LiveData<String> getActionError() {
        return actionError;
    }

    public void clearSubmittedNavigation() {
        submittedNavigation.setValue(null);
    }

    public void clearActionError() {
        actionError.setValue(null);
    }

    public boolean isReadOnly() {
        return isReadOnly;
    }

    public boolean isSubmitting() {
        return submitting;
    }

    public boolean isFinished() {
        return finished;
    }

    public int getTotalQuestions() {
        List<Question> list = questions.getValue();
        return list != null ? list.size() : 0;
    }

    public boolean isLastQuestion() {
        List<Question> questionList = questions.getValue();
        Integer index = currentIndex.getValue();
        if (questionList == null || questionList.isEmpty() || index == null) {
            return false;
        }
        return index >= questionList.size() - 1;
    }

    // xử lý text của ô khi người dùng tới câu hỏi cuối cùng
    public String lastQuestion() {
        if (isLastQuestion()) {
            return isReadOnly ? "Quay lại" : "Nộp bài";
        }
        return "Tiếp theo";
    }

    public void nextQuestion() {
        List<Question> list = questions.getValue();
        if (list == null || list.isEmpty()) {
            return;
        }
        if (isLastQuestion()) {
            if (!isReadOnly) {
                submitTest();
            }
            return;
        }
        int nextIdx = (currentIndex.getValue() != null ? currentIndex.getValue() : 0) + 1;
        if (nextIdx >= list.size()) {
            return;
        }
        currentIndex.setValue(nextIdx);
        question.setValue(list.get(nextIdx));
        setCurrentIndex();
        if (!isReadOnly && !finished && !submitting) {
            persistLocalProgress();
        }
    }

    /** Nhảy tới câu {@code index} (từ sơ đồ câu hỏi); bỏ qua nếu ngoài phạm vi hoặc bài chưa tải. */
    public void goToQuestion(int index) {
        List<Question> list = questions.getValue();
        if (index < 0) {
            return;
        }
        if (list == null || list.isEmpty()) {
            pendingIndex = index; // bài chưa tải xong: áp dụng khi tải xong
            return;
        }
        if (index >= list.size()) {
            return;
        }
        currentIndex.setValue(index);
        question.setValue(list.get(index));
        setCurrentIndex();
        if (!isReadOnly && !finished && !submitting) {
            persistLocalProgress();
        }
    }

    public void previousQuestion() {
        List<Question> list = questions.getValue();
        Integer idx = currentIndex.getValue();
        if (list == null || list.isEmpty() || idx == null || idx <= 0) {
            return;
        }
        int prevIdx = idx - 1;
        currentIndex.setValue(prevIdx);
        question.setValue(list.get(prevIdx));
        setCurrentIndex();
        if (!isReadOnly && !finished && !submitting) {
            persistLocalProgress();
        }
    }

    // cập nhật chuỗi vị trí câu hỏi hiện tại (ví dụ: 1/10)
    private void setCurrentIndex() {
        List<Question> list = questions.getValue();
        Integer idx = currentIndex.getValue();
        int total = list != null ? list.size() : 0;
        int displayIdx = (idx != null ? idx : 0) + 1;
        formattedIndex.setValue(total > 0 ? (displayIdx + "/" + total) : "0/0");
    }


    // ==================== THỜI GIAN ====================

    public LiveData<String> getTime() {
        return formattedTime;
    }

    public LiveData<Long> getEndTime() {
        return endTime;
    }

    public long getEndTimeMs() {
        Long end = endTime.getValue();
        return end != null ? end : 0L;
    }

    // thiết lập mốc endTime khi bắt đầu bài kiểm tra mới từ thời lượng (milliseconds)
    public void setEndTimeFromDuration(long durationMs) {
        if (isReadOnly) {
            return;
        }
        endTime.setValue(System.currentTimeMillis() + Math.max(0L, durationMs));
        startTimer();
    }

    // khôi phục mốc endTime đã lưu từ RoomDB khi tiếp tục bài kiểm tra dở dang
    public void setEndTime(long endTimeMs) {
        if (isReadOnly) {
            return;
        }
        endTime.setValue(endTimeMs);
        startTimer();
    }

    @Override
    protected void onCleared() {
        cleared = true;
        if (countDownTimer != null) {
            countDownTimer.cancel();
            countDownTimer = null;
        }
        if (getRemainingTimeMs() > 0L) {
            TestTimeService.stop(application);
        }
        super.onCleared();
    }

    // tính thời gian còn lại (milliseconds) dựa trên mốc endTime và thời gian thực hiện tại
    public long getRemainingTimeMs() {
        Long end = endTime.getValue();
        if (end == null || end <= 0L) {
            return 0L;
        }
        return Math.max(0L, end - System.currentTimeMillis());
    }

    // trả về giá trị thời gian dạng text đang hiển thị (ví dụ: 28:16)
    public String getRemainingTimeText() {
        String value = formattedTime.getValue();
        return value != null ? value : "00:00";
    }

    /**
     * thời gian sẽ kéo hết kể cả khi tắt màn hình và hiện lên thanh notification bar
     */
    private void startTimer() {
        if (isReadOnly || finished) {
            return;
        }
        long remainingMs = getRemainingTimeMs();
        if (remainingMs <= 0L) {
            convertStandard(0L);
            submitTest();
            return;
        }

        if (countDownTimer != null) {
            countDownTimer.cancel();
        }

        countDownTimer = new CountDownTimer(remainingMs, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                convertStandard(getRemainingTimeMs());
            }

            @Override
            public void onFinish() {
                convertStandard(0L);
                submitTest();
            }
        };

        countDownTimer.start();
    }

    /**
     * chuyển thời gian dạng ms, sang dạng hh:mm:ss
     * ta chỉ thêm hh trong trường hợp mm >= 60
     */
    @SuppressLint("DefaultLocale")
    private void convertStandard(long remainingMs) {
        int totalSeconds = (int) (Math.max(0L, remainingMs) / 1000L);
        int hour = totalSeconds / 3600;
        int minutes = (totalSeconds % 3600) / 60;
        int seconds = totalSeconds % 60;

        String convertedResult = String.format("%02d:%02d", minutes, seconds);
        if (hour != 0) {
            convertedResult = String.format("%02d:%02d:%02d", hour, minutes, seconds);
        }

        formattedTime.setValue(convertedResult);
    }


    // ==================== TƯƠNG TÁC LÀM BÀI (CHỌN ĐÁP ÁN & BOOKMARK) ====================

    public void mark(boolean state) {
        if (isReadOnly || finished || submitting) {
            return;
        }
        StringBuilder currentBookmarks = bookmarkedFlags.getValue();
        Integer idx = currentIndex.getValue();
        if (currentBookmarks == null || idx == null || idx < 0 || idx >= currentBookmarks.length()) {
            return;
        }
        currentBookmarks.setCharAt(idx, state ? '1' : '0');
        bookmarkedFlags.setValue(currentBookmarks);
        persistLocalProgress();
    }

    public boolean isMarked() {
        StringBuilder currentBookmarks = bookmarkedFlags.getValue();
        Integer idx = currentIndex.getValue();
        if (currentBookmarks == null || idx == null || idx < 0 || idx >= currentBookmarks.length()) {
            return false;
        }
        return currentBookmarks.charAt(idx) == '1';
    }

    public void chooseAnswer(char chosen) {
        if (isReadOnly || finished || submitting) {
            return;
        }
        StringBuilder currentChoices = userChoices.getValue();
        Integer idx = currentIndex.getValue();
        if (currentChoices == null || idx == null || idx < 0 || idx >= currentChoices.length()) {
            return;
        }
        currentChoices.setCharAt(idx, chosen);
        userChoices.setValue(currentChoices);
        persistLocalProgress();

        if (!isWrong && attemptId > 0L) {
            Question currentQ = question.getValue();
            int optIdx = TestRepository.choiceCharToIndex(chosen);
            long qId = currentQ != null ? currentQ.getQuestionId() : 0L;
            long optId = (currentQ != null && optIdx >= 0) ? currentQ.getOptionId(optIdx) : 0L;
            if (qId > 0L && optId > 0L) {
                execute(repository.saveAnswer(attemptId, qId, optId), answerSaveState);
            }
        }
    }

    public void cancelAnswer(char chosen) {
        if (isReadOnly || finished || submitting) {
            return;
        }
        StringBuilder currentChoices = userChoices.getValue();
        Integer idx = currentIndex.getValue();
        if (currentChoices == null || idx == null || idx < 0 || idx >= currentChoices.length()) {
            return;
        }
        currentChoices.setCharAt(idx, '0');
        userChoices.setValue(currentChoices);
        persistLocalProgress();

        // Bỏ chọn cũng phải báo server, nếu không server vẫn chấm theo đáp án cũ.
        if (!isWrong && attemptId > 0L) {
            Question currentQ = question.getValue();
            long qId = currentQ != null ? currentQ.getQuestionId() : 0L;
            if (qId > 0L) {
                execute(repository.clearAnswer(attemptId, qId), answerSaveState);
            }
        }
    }

    public String getChoice() {
        StringBuilder currentChoices = userChoices.getValue();
        Integer idx = currentIndex.getValue();
        if (currentChoices == null || idx == null || idx < 0 || idx >= currentChoices.length()) {
            return "0";
        }
        return String.valueOf(currentChoices.charAt(idx));
    }

    // Lấy danh sách chỉ số các câu hỏi đã làm
    public ArrayList<Integer> getFinishedQuestionIndexes() {
        ArrayList<Integer> finishedList = new ArrayList<>();
        StringBuilder choices = userChoices.getValue();
        if (choices == null) {
            return finishedList;
        }
        for (int i = 0; i < choices.length(); ++i) {
            if (choices.charAt(i) != '0') {
                finishedList.add(i);
            }
        }
        return finishedList;
    }

    // Lấy danh sách chỉ số các câu hỏi đã đánh dấu (bookmark)
    public ArrayList<Integer> getBookmarkedQuestionIndexes() {
        ArrayList<Integer> bookmarked = new ArrayList<>();
        StringBuilder bookmarks = bookmarkedFlags.getValue();
        if (bookmarks == null) {
            return bookmarked;
        }
        for (int i = 0; i < bookmarks.length(); ++i) {
            if (bookmarks.charAt(i) == '1') {
                bookmarked.add(i);
            }
        }
        return bookmarked;
    }

    // Lấy danh sách chỉ số các câu hỏi chưa làm
    public ArrayList<Integer> getNotFinishedQuestionIndexes() {
        ArrayList<Integer> notFinished = new ArrayList<>();
        StringBuilder choices = userChoices.getValue();
        if (choices == null) {
            return notFinished;
        }
        for (int i = 0; i < choices.length(); ++i) {
            if (choices.charAt(i) == '0') {
                notFinished.add(i);
            }
        }
        return notFinished;
    }


    // ==================== CHẤM BÀI & NỘP BÀI & LƯU DỮ LIỆU ====================

    public void loadSession(
            long testId,
            long attemptId,
            boolean retryWrong,
            boolean readOnly,
            int startIndex
    ) {
        if (sessionLoaded) {
            if (startIndex >= 0) {
                List<Question> currentList = questions.getValue();
                if (currentList != null && startIndex < currentList.size()) {
                    currentIndex.setValue(startIndex);
                    question.setValue(currentList.get(startIndex));
                    setCurrentIndex();
                }
            }
            return;
        }
        sessionLoaded = true;
        this.testId = testId;
        this.attemptId = attemptId;
        this.isWrong = retryWrong;
        this.isReadOnly = readOnly;
        this.sessionStartedAtMs = System.currentTimeMillis();

        if (testId <= 0L) {
            return;
        }

        NETWORK_EXECUTOR.execute(() -> {
            try {
                TestTakingRepository.SessionData session = repository.loadSession(
                        testId, attemptId, retryWrong, readOnly, startIndex
                );
                if (!cleared) {
                    applySessionOnBackground(session);
                }
            } catch (ApiException e) {
                if (!cleared) {
                    sessionLoaded = false;
                    actionError.postValue(e.getUserMessage());
                }
            } catch (RuntimeException e) {
                if (!cleared) {
                    sessionLoaded = false;
                    actionError.postValue("Không tải được nội dung bài kiểm tra.");
                }
            }
        });
    }

    private void applySessionOnBackground(@NonNull TestTakingRepository.SessionData session) {
        this.testId = session.testId;
        this.attemptId = session.attemptId;
        this.tid = session.tid;
        this.testTitle = session.testTitle;
        this.durationSeconds = session.durationSeconds;
        this.isWrong = session.retryWrong;
        this.isReadOnly = session.readOnly;
        this.finished = session.readOnly;
        this.answer = session.answerKey;
        this.isRetry = !session.readOnly;

        List<Question> loaded = new ArrayList<>(session.questions);
        StringBuilder choiceBuilder = new StringBuilder(session.userChoice);
        StringBuilder flagBuilder = new StringBuilder(session.flagged);
        int idx = session.currentIndex;

        runOnMain(() -> {
            if (cleared) {
                return;
            }
            readOnlyMode.setValue(session.readOnly);
            userChoices.setValue(choiceBuilder);
            bookmarkedFlags.setValue(flagBuilder);
            questions.setValue(loaded);
            currentIndex.setValue(idx);
            if (!loaded.isEmpty() && idx >= 0 && idx < loaded.size()) {
                question.setValue(loaded.get(idx));
            }
            setCurrentIndex();
            if (pendingIndex >= 0 && pendingIndex < loaded.size()) {
                currentIndex.setValue(pendingIndex);
                question.setValue(loaded.get(pendingIndex));
                setCurrentIndex();
            }
            pendingIndex = -1;

            if (session.readOnly) {
                endTime.setValue(0L);
                formattedTime.setValue("Xem lại");
                return;
            }

            if (session.endTimeMs > 0L) {
                if (session.endTimeMs <= System.currentTimeMillis()) {
                    endTime.setValue(session.endTimeMs);
                    convertStandard(0L);
                    submitTest();
                } else {
                    endTime.setValue(session.endTimeMs);
                    convertStandard(getRemainingTimeMs());
                    startTimer();
                }
            } else if (session.durationSeconds > 0L) {
                setEndTimeFromDuration(session.durationSeconds * 1000L);
            }
        });
    }

    private void persistLocalProgress() {
        if (tid <= 0L || isReadOnly || submitting || finished) {
            return;
        }
        String choicesStr = userChoices.getValue() != null ? userChoices.getValue().toString() : "";
        String flagsStr = bookmarkedFlags.getValue() != null ? bookmarkedFlags.getValue().toString() : "";
        int idx = currentIndex.getValue() != null ? currentIndex.getValue() : 0;
        repository.saveLocalProgress(tid, choicesStr, flagsStr, idx);
    }

    /**
     * gửi dữ liệu về repo:
     * state == true -> nộp bài lên server và RoomDB
     * state == false -> lưu tiến độ cục bộ vào RoomDB (bỏ qua nếu đang nộp, đã hoàn thành hoặc chỉ đọc)
     */
    public void sendData(boolean state) {
        if (state) {
            submitTest();
            return;
        }
        if (submitting || finished || isReadOnly) {
            return;
        }
        persistLocalProgress();
    }

    public void submitTest() {
        if (submitting || finished || isReadOnly) {
            return;
        }
        submitting = true;

        final String choicesStr = userChoices.getValue() != null ? userChoices.getValue().toString() : "";
        final String flaggedStr = bookmarkedFlags.getValue() != null ? bookmarkedFlags.getValue().toString() : "";
        final int total = getTotalQuestions();
        final long remainingMs = getRemainingTimeMs();
        final long fallbackElapsedSec;
        if (durationSeconds > 0L && getEndTimeMs() > 0L) {
            fallbackElapsedSec = Math.max(0L, durationSeconds - (remainingMs / 1000L));
        } else if (sessionStartedAtMs > 0L) {
            fallbackElapsedSec = Math.max(0L, (System.currentTimeMillis() - sessionStartedAtMs) / 1000L);
        } else {
            fallbackElapsedSec = 0L;
        }

        if (!isWrong && attemptId > 0L) {
            NETWORK_EXECUTOR.execute(() -> {
                try {
                    TestAttemptRemote remote = repository.submitAttemptToServer(
                            testId,
                            attemptId,
                            tid,
                            testTitle,
                            choicesStr,
                            flaggedStr,
                            fallbackElapsedSec
                    );
                    if (!cleared) {
                        finished = true;
                        submitting = false;
                        long navTestId = remote.getTestId() > 0L ? remote.getTestId() : testId;
                        runOnMain(() -> {
                            stopTimersAndNotification();
                            submittedNavigation.setValue(new SubmissionNav(navTestId, attemptId));
                        });
                    }
                } catch (ApiException e) {
                    if (!cleared) {
                        if ((e.getKind() == ApiException.Kind.NETWORK || e.getKind() == ApiException.Kind.TIMEOUT)
                                && hasCompleteAnswerKey(total)) {
                            markTest();
                            repository.saveLocalSubmissionResult(
                                    testId,
                                    attemptId,
                                    tid,
                                    testTitle,
                                    correctScore,
                                    incorrectScore,
                                    total,
                                    fallbackElapsedSec,
                                    choicesStr,
                                    flaggedStr
                            );
                            finished = true;
                            submitting = false;
                            runOnMain(() -> {
                                stopTimersAndNotification();
                                submittedNavigation.setValue(new SubmissionNav(testId, attemptId));
                            });
                        } else {
                            submitting = false;
                            restoreTimerAfterTransientSubmitFailure();
                            actionError.postValue(e.getUserMessage());
                        }
                    }
                } catch (RuntimeException e) {
                    if (!cleared) {
                        submitting = false;
                        restoreTimerAfterTransientSubmitFailure();
                        actionError.postValue("Không thể nộp bài kiểm tra. Vui lòng thử lại.");
                    }
                }
            });
            return;
        }

        // Chế độ làm lại các câu sai cục bộ (attemptId == 0L) hoặc phiên cục bộ
        stopTimersAndNotification();
        markTest();
        final int finalCorrect = correctScore;
        final int finalIncorrect = incorrectScore;
        NETWORK_EXECUTOR.execute(() -> {
            repository.saveLocalSubmissionResult(
                    testId,
                    0L,
                    tid,
                    testTitle,
                    finalCorrect,
                    finalIncorrect,
                    total,
                    fallbackElapsedSec,
                    choicesStr,
                    flaggedStr
            );
            if (!cleared) {
                finished = true;
                submitting = false;
                submittedNavigation.postValue(new SubmissionNav(testId, 0L));
            }
        });
    }

    private void stopTimersAndNotification() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
            countDownTimer = null;
        }
        TestTimeService.stop(application);
    }

    private void restoreTimerAfterTransientSubmitFailure() {
        runOnMain(() -> {
            if (cleared || finished || submitting || isReadOnly) {
                return;
            }
            long currentEndMs = getEndTimeMs();
            if (currentEndMs > System.currentTimeMillis()) {
                if (countDownTimer == null) {
                    startTimer();
                }
                endTime.setValue(currentEndMs);
            }
        });
    }

    private boolean hasCompleteAnswerKey(int total) {
        if (total <= 0 || answer == null || answer.length() < total) {
            return false;
        }
        for (int i = 0; i < total; i++) {
            char ch = Character.toUpperCase(answer.charAt(i));
            if (ch < 'A' || ch > 'D') {
                return false;
            }
        }
        return true;
    }

    // lấy dữ liệu trực tiếp từ userChoices và đáp án để lấy các câu sai
    public List<Question> getIncorrectQuestions() {
        List<Question> incorrect = new ArrayList<>();
        StringBuilder choices = userChoices.getValue();
        List<Question> list = questions.getValue();
        if (choices == null || list == null) {
            return incorrect;
        }
        int len = Math.min(choices.length(), list.size());
        for (int i = 0; i < len; ++i) {
            char picked = Character.toUpperCase(choices.charAt(i));
            char expected = (answer != null && i < answer.length())
                    ? Character.toUpperCase(answer.charAt(i))
                    : '0';
            if (expected == '0' && list.get(i).getCorrectOption() >= 0) {
                expected = TestRepository.indexToChoiceChar(list.get(i).getCorrectOption());
            }
            if (expected != '0') {
                if (picked != expected) {
                    incorrect.add(list.get(i));
                }
            } else if (picked == '0') {
                incorrect.add(list.get(i));
            }
        }
        return incorrect;
    }

    public int getCorrect() {
        return correctScore;
    }

    public int getIncorrect() {
        return incorrectScore;
    }

    /**
     * Chấm điểm dựa trên answer và userChoices nhưng giữ nguyên ký tự lựa chọn ('A'..'D', '0')
     * trong userChoices để phục vụ hiển thị và lưu RoomDB.
     */
    public void markTest() {
        StringBuilder choices = userChoices.getValue();
        List<Question> list = questions.getValue();
        if (choices == null) {
            return;
        }
        correctScore = 0;
        incorrectScore = 0;
        int len = list != null && !list.isEmpty()
                ? Math.min(choices.length(), list.size())
                : (answer != null ? Math.min(answer.length(), choices.length()) : 0);
        for (int i = 0; i < len; ++i) {
            char picked = Character.toUpperCase(choices.charAt(i));
            char expected = (answer != null && i < answer.length())
                    ? Character.toUpperCase(answer.charAt(i))
                    : '0';
            if (expected == '0' && list != null && i < list.size() && list.get(i).getCorrectOption() >= 0) {
                expected = TestRepository.indexToChoiceChar(list.get(i).getCorrectOption());
            }
            if (picked != '0' && expected != '0' && picked == expected) {
                correctScore++;
            } else {
                incorrectScore++;
            }
        }
    }

    /** Cho phép unit test nạp câu hỏi và đáp án mà không cần RoomDB. */
    public void setSessionForTest(
            @NonNull List<Question> testQuestions,
            @NonNull String answerKey,
            @Nullable String initialChoices
    ) {
        this.answer = answerKey;
        List<Question> copy = new ArrayList<>(testQuestions);
        questions.setValue(copy);
        assignValue(copy.size());
        if (initialChoices != null) {
            StringBuilder sb = new StringBuilder(copy.size());
            for (int i = 0; i < copy.size(); i++) {
                sb.append(i < initialChoices.length() ? initialChoices.charAt(i) : '0');
            }
            userChoices.setValue(sb);
        }
        currentIndex.setValue(0);
        if (!copy.isEmpty()) {
            question.setValue(copy.get(0));
        }
        setCurrentIndex();
    }

    private void runOnMain(@NonNull Runnable runnable) {
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            runnable.run();
        } else {
            new android.os.Handler(android.os.Looper.getMainLooper()).post(runnable);
        }
    }
}
