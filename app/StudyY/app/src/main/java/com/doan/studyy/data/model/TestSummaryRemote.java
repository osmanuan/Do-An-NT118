package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/** Tom tat bo de thi, khop ca {@code TestSummaryResponse} va {@code StudyTestResponse}. */
public final class TestSummaryRemote {

    public static final String DRAFT = "DRAFT";
    public static final String PUBLISHED = "PUBLISHED";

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

    @SerializedName("status")
    @Nullable
    private String status;

    @SerializedName("publishedAt")
    @Nullable
    private String publishedAt;

    @SerializedName("createdAt")
    @Nullable
    private String createdAt;

    @SerializedName("updatedAt")
    @Nullable
    private String updatedAt;

    @SerializedName("shuffleQuestions")
    private boolean shuffleQuestions;

    @SerializedName("shuffleAnswers")
    private boolean shuffleAnswers;

    @SerializedName("showResults")
    @Nullable
    private Boolean showResults;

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
    public String getStatus() {
        return status;
    }

    @Nullable
    public String getPublishedAt() {
        return publishedAt;
    }

    @Nullable
    public String getCreatedAt() {
        return createdAt;
    }

    @Nullable
    public String getUpdatedAt() {
        return updatedAt;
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
}
