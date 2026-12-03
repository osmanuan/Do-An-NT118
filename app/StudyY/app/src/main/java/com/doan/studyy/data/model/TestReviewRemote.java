package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

/** Xem lai mot luot lam, khop {@code AttemptReviewResponse}. */
public final class TestReviewRemote {

    @SerializedName("attemptId")
    private long attemptId;

    @SerializedName("totalQuestions")
    private int totalQuestions;

    @SerializedName("correctCount")
    private int correctCount;

    @SerializedName("wrongCount")
    private int wrongCount;

    @SerializedName("questions")
    @Nullable
    private List<Question> questions;

    public long getAttemptId() {
        return attemptId;
    }

    public int getTotalQuestions() {
        return totalQuestions;
    }

    public int getCorrectCount() {
        return correctCount;
    }

    public int getWrongCount() {
        return wrongCount;
    }

    @NonNull
    public List<Question> getQuestions() {
        return questions == null ? new ArrayList<>() : questions;
    }

    public static final class Question {

        @SerializedName("questionId")
        private long questionId;

        @SerializedName("questionOrder")
        private int questionOrder;

        @SerializedName("content")
        @Nullable
        private String content;

        @SerializedName("selectedOptionId")
        @Nullable
        private Long selectedOptionId;

        @SerializedName("correct")
        @Nullable
        private Boolean correct;

        @SerializedName("options")
        @Nullable
        private List<Option> options;

        public long getQuestionId() {
            return questionId;
        }

        public int getQuestionOrder() {
            return questionOrder;
        }

        @NonNull
        public String getContent() {
            return content == null ? "" : content;
        }

        @Nullable
        public Long getSelectedOptionId() {
            return selectedOptionId;
        }

        public boolean isCorrect() {
            return Boolean.TRUE.equals(correct);
        }

        @NonNull
        public List<Option> getOptions() {
            return options == null ? new ArrayList<>() : options;
        }
    }

    public static final class Option {

        @SerializedName("id")
        private long id;

        @SerializedName("optionOrder")
        private int optionOrder;

        @SerializedName("content")
        @Nullable
        private String content;

        @SerializedName("selected")
        private boolean selected;

        @SerializedName("correct")
        private boolean correct;

        public long getId() {
            return id;
        }

        public int getOptionOrder() {
            return optionOrder;
        }

        @NonNull
        public String getContent() {
            return content == null ? "" : content;
        }

        public boolean isSelected() {
            return selected;
        }

        public boolean isCorrect() {
            return correct;
        }
    }
}
