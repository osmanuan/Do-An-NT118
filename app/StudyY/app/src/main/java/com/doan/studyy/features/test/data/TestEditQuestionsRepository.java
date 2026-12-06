package com.doan.studyy.features.test.data;

import android.app.Application;

import androidx.annotation.NonNull;

import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.core.network.ApiException;
import com.doan.studyy.core.network.body.UpdateOptionBody;
import com.doan.studyy.core.network.body.UpdateQuestionBody;
import com.doan.studyy.data.model.OwnerQuestionRemote;
import com.doan.studyy.data.model.TestSummaryRemote;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Nguồn dữ liệu màn "Sửa câu hỏi": đọc, sửa, xóa câu hỏi của đề do mình sở hữu. */
public class TestEditQuestionsRepository extends TestRepository {

    /** Kết quả tải: thông tin đề kèm danh sách câu hỏi đã sắp theo thứ tự. */
    public static final class Loaded {
        @NonNull public final TestSummaryRemote summary;
        @NonNull public final List<OwnerQuestionRemote> questions;

        Loaded(@NonNull TestSummaryRemote summary, @NonNull List<OwnerQuestionRemote> questions) {
            this.summary = summary;
            this.questions = questions;
        }
    }

    public TestEditQuestionsRepository() {
        super();
    }

    public TestEditQuestionsRepository(@NonNull Application application) {
        super(application);
    }

    /** GET đề + câu hỏi từ server rồi ghi cache RoomDB để màn làm bài dùng dữ liệu mới. */
    @NonNull
    public Loaded load(long testId) throws ApiException {
        TestSummaryRemote summary = ApiClient.get().api().ownedTest(testId).execute();
        if (summary == null) {
            throw new ApiException(ApiException.Kind.PARSE, 0, "Không đọc được thông tin đề thi.");
        }
        List<OwnerQuestionRemote> remote = ApiClient.get().api().ownedTestQuestions(testId).execute();
        List<OwnerQuestionRemote> questions = new ArrayList<>(
                remote != null ? remote : Collections.emptyList());
        questions.sort(Comparator.comparingInt(OwnerQuestionRemote::getQuestionOrder));
        cacheOwnerTest(summary, questions, "MINE");
        return new Loaded(summary, questions);
    }

    /**
     * Lưu một câu hỏi đã sửa: nội dung câu, nội dung từng đáp án và đáp án đúng.
     * Chỉ gửi những phần thật sự đổi. Server chỉ cho một đáp án đúng nên phải bỏ đáp án đúng
     * cũ TRƯỚC khi đặt đáp án đúng mới.
     */
    public void saveQuestion(
            long testId,
            @NonNull OwnerQuestionRemote original,
            @NonNull String content,
            @NonNull List<String> optionTexts,
            int correctIndex
    ) throws ApiException {
        List<OwnerQuestionRemote.Option> options = sortedOptions(original);
        if (!content.equals(original.getContent())) {
            ApiClient.get().api()
                    .updateQuestion(testId, original.getId(), new UpdateQuestionBody(content))
                    .execute();
        }
        for (int i = 0; i < options.size() && i < optionTexts.size(); i++) {
            OwnerQuestionRemote.Option opt = options.get(i);
            String text = optionTexts.get(i);
            if (!text.equals(opt.getContent())) {
                ApiClient.get().api()
                        .updateOption(testId, original.getId(), opt.getId(),
                                new UpdateOptionBody(text, null))
                        .execute();
            }
        }
        int oldCorrect = correctIndexOf(options);
        if (correctIndex >= 0 && correctIndex < options.size() && correctIndex != oldCorrect) {
            if (oldCorrect >= 0) {
                ApiClient.get().api()
                        .updateOption(testId, original.getId(), options.get(oldCorrect).getId(),
                                new UpdateOptionBody(null, Boolean.FALSE))
                        .execute();
            }
            ApiClient.get().api()
                    .updateOption(testId, original.getId(), options.get(correctIndex).getId(),
                            new UpdateOptionBody(null, Boolean.TRUE))
                    .execute();
        }
    }

    public void deleteQuestion(long testId, long questionId) throws ApiException {
        ApiClient.get().api().deleteQuestion(testId, questionId).execute();
    }

    @NonNull
    public static List<OwnerQuestionRemote.Option> sortedOptions(@NonNull OwnerQuestionRemote q) {
        List<OwnerQuestionRemote.Option> options = new ArrayList<>(q.getOptions());
        options.sort(Comparator.comparingInt(OwnerQuestionRemote.Option::getOptionOrder));
        return options;
    }

    public static int correctIndexOf(@NonNull List<OwnerQuestionRemote.Option> options) {
        for (int i = 0; i < options.size(); i++) {
            if (options.get(i).isCorrect()) {
                return i;
            }
        }
        return -1;
    }
}
