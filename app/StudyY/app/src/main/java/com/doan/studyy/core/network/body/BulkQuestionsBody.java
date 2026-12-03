package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

/**
 * Body cua {@code POST /tests/{id}/questions/bulk}: nhieu cau, moi cau co it
 * nhat 2 dap an va dung 1 dap an dung. Server tao tat ca hoac khong tao gi.
 */
public final class BulkQuestionsBody {

    @SerializedName("questions")
    @NonNull
    private final List<Question> questions = new ArrayList<>();

    /** Them mot cau; {@code correct} la vi tri (tu 0) cua dap an dung trong {@code options}. */
    @NonNull
    public BulkQuestionsBody add(@NonNull String content, @NonNull List<String> options, int correct) {
        List<Option> list = new ArrayList<>();
        for (int i = 0; i < options.size(); i++) {
            list.add(new Option(options.get(i), i == correct));
        }
        questions.add(new Question(content, list));
        return this;
    }

    public int size() {
        return questions.size();
    }

    private static final class Question {
        @SerializedName("content")
        final String content;
        @SerializedName("options")
        final List<Option> options;

        Question(String content, List<Option> options) {
            this.content = content;
            this.options = options;
        }
    }

    private static final class Option {
        @SerializedName("content")
        final String content;
        @SerializedName("correct")
        final boolean correct;

        Option(String content, boolean correct) {
            this.content = content;
            this.correct = correct;
        }
    }
}
