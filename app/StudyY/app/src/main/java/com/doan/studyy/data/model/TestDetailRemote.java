package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

/** Chi tiet de thi cong khai, khop {@code PublicTestDetailResponse}. */
public final class TestDetailRemote {

    @SerializedName("id")
    private long id;

    @SerializedName("code")
    @Nullable
    private String code;

    @SerializedName("title")
    @Nullable
    private String title;

    @SerializedName("description")
    @Nullable
    private String description;

    @SerializedName("durationSeconds")
    private int durationSeconds;

    @SerializedName("questionCount")
    private int questionCount;

    @SerializedName("publishedAt")
    @Nullable
    private String publishedAt;

    @SerializedName("shuffleQuestions")
    private boolean shuffleQuestions;

    @SerializedName("shuffleAnswers")
    private boolean shuffleAnswers;

    @SerializedName("showResults")
    @Nullable
    private Boolean showResults;

    @SerializedName("questions")
    @Nullable
    private List<Question> questions;

    public long getId() {
        return id;
    }

    @NonNull
    public String getCode() {
        return code == null ? "" : code;
    }

    @NonNull
    public String getTitle() {
        return title == null ? "" : title;
    }

    @NonNull
    public String getDescription() {
        return description == null ? "" : description;
    }

    public int getDurationSeconds() {
        return durationSeconds;
    }

    public int getQuestionCount() {
        return questionCount;
    }

    @Nullable
    public String getPublishedAt() {
        return publishedAt;
    }

    @NonNull
    public List<Question> getQuestions() {
        return questions == null ? new ArrayList<>() : questions;
    }

    public boolean isShuffleQuestions() {
        return shuffleQuestions;
    }

    public boolean isShuffleAnswers() {
        return shuffleAnswers;
    }

    public boolean isShowResults() {
        return showResults == null || showResults;
    }

    public static final class Question {

        @SerializedName("id")
        private long id;

        @SerializedName("questionOrder")
        private int questionOrder;

        @SerializedName("content")
        @Nullable
        private String content;

        @SerializedName("options")
        @Nullable
        private List<Option> options;

        public long getId() {
            return id;
        }

        public int getQuestionOrder() {
            return questionOrder;
        }

        @NonNull
        public String getContent() {
            return content == null ? "" : content;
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
    }
}
