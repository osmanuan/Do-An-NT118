package com.doan.studyy.features.test.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.network.ApiException;
import com.doan.studyy.data.model.OwnerQuestionRemote;
import com.doan.studyy.data.model.TestSummaryRemote;
import com.doan.studyy.features.test.data.TestEditQuestionsRepository;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** ViewModel màn "Sửa câu hỏi": tải, tìm kiếm (lọc cục bộ), sửa và xóa câu hỏi. */
public class TestEditQuestionsViewModel extends TestViewModel {

    private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "studyy-test-edit-questions");
        t.setDaemon(true);
        return t;
    });

    private final TestEditQuestionsRepository repository;

    private final MutableLiveData<List<OwnerQuestionRemote>> visible = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Integer> totalCount = new MutableLiveData<>(0);
    private final MutableLiveData<Boolean> draft = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> busy = new MutableLiveData<>(false);
    private final MutableLiveData<String> message = new MutableLiveData<>();

    private List<OwnerQuestionRemote> all = new ArrayList<>();
    private String query = "";
    private long testId;

    public TestEditQuestionsViewModel(@NonNull Application application) {
        super(application);
        repository = new TestEditQuestionsRepository(application);
    }

    @NonNull
    public LiveData<List<OwnerQuestionRemote>> getVisible() {
        return visible;
    }

    @NonNull
    public LiveData<Integer> getTotalCount() {
        return totalCount;
    }

    /** True khi đề còn là bản nháp (chỉ khi đó mới được xóa câu hỏi). */
    @NonNull
    public LiveData<Boolean> getDraft() {
        return draft;
    }

    @NonNull
    public LiveData<Boolean> getBusy() {
        return busy;
    }

    @NonNull
    public LiveData<String> getMessage() {
        return message;
    }

    public void clearMessage() {
        message.setValue(null);
    }

    public void load(long testId) {
        this.testId = testId;
        if (testId <= 0L) {
            return;
        }
        busy.setValue(true);
        IO.execute(() -> {
            try {
                TestEditQuestionsRepository.Loaded loaded = repository.load(testId);
                draft.postValue(TestSummaryRemote.DRAFT.equalsIgnoreCase(loaded.summary.getStatus()));
                applyList(loaded.questions);
            } catch (ApiException e) {
                message.postValue(e.getUserMessage());
            } catch (RuntimeException e) {
                message.postValue("Không tải được danh sách câu hỏi.");
            } finally {
                busy.postValue(false);
            }
        });
    }

    public void setQuery(@Nullable String q) {
        query = q == null ? "" : q;
        publish();
    }

    public void save(
            @NonNull OwnerQuestionRemote original,
            @NonNull String content,
            @NonNull List<String> options,
            int correctIndex
    ) {
        if (Boolean.TRUE.equals(busy.getValue())) {
            return;
        }
        busy.setValue(true);
        IO.execute(() -> {
            try {
                repository.saveQuestion(testId, original, content, options, correctIndex);
                message.postValue("Đã lưu câu hỏi");
                TestEditQuestionsRepository.Loaded loaded = repository.load(testId);
                applyList(loaded.questions);
            } catch (ApiException e) {
                message.postValue(e.getUserMessage());
            } catch (RuntimeException e) {
                message.postValue("Không lưu được câu hỏi.");
            } finally {
                busy.postValue(false);
            }
        });
    }

    public void delete(long questionId) {
        if (Boolean.TRUE.equals(busy.getValue())) {
            return;
        }
        busy.setValue(true);
        IO.execute(() -> {
            try {
                repository.deleteQuestion(testId, questionId);
                message.postValue("Đã xóa câu hỏi");
                TestEditQuestionsRepository.Loaded loaded = repository.load(testId);
                applyList(loaded.questions);
            } catch (ApiException e) {
                message.postValue(e.getUserMessage());
            } catch (RuntimeException e) {
                message.postValue("Không xóa được câu hỏi.");
            } finally {
                busy.postValue(false);
            }
        });
    }

    private void applyList(@NonNull List<OwnerQuestionRemote> list) {
        all = new ArrayList<>(list);
        totalCount.postValue(all.size());
        publish();
    }

    private void publish() {
        String needle = fold(query);
        List<OwnerQuestionRemote> out = new ArrayList<>();
        for (OwnerQuestionRemote q : all) {
            if (needle.isEmpty() || matches(q, needle)) {
                out.add(q);
            }
        }
        visible.postValue(out);
    }

    private static boolean matches(@NonNull OwnerQuestionRemote q, @NonNull String needle) {
        if (fold(q.getContent()).contains(needle)) {
            return true;
        }
        for (OwnerQuestionRemote.Option o : q.getOptions()) {
            if (fold(o.getContent()).contains(needle)) {
                return true;
            }
        }
        return false;
    }

    /** Bỏ dấu và chữ hoa để tìm "cau hoi" ra được "Câu hỏi". */
    @NonNull
    static String fold(@Nullable String s) {
        if (s == null) {
            return "";
        }
        String n = Normalizer.normalize(s.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .replace('đ', 'd')
                .replace('Đ', 'D');
        return n.toLowerCase(Locale.ROOT);
    }
}
