package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * Mot de trong danh sach, khop {@code TestSummaryResponse} (tim kiem cong khai) va
 * {@code StudyTestResponse} (de cua toi, co them {@code status}).
 */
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

    /** Chi co o danh sach "de cua toi". */
    @SerializedName("status")
    @Nullable
    private String status;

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
}
