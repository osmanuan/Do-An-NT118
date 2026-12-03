package com.doan.studyy.data.model;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * Mot luot lam bai. Dung chung cho {@code AttemptStartResponse} (co
 * {@code expiresAt}) va {@code AttemptResultResponse} (co dem cau dung/sai).
 */
public final class TestAttemptRemote {

    @SerializedName("attemptId")
    private long attemptId;

    @SerializedName("testId")
    private long testId;

    @SerializedName("attemptNo")
    private int attemptNo;

    @SerializedName("totalQuestions")
    private int totalQuestions;

    @SerializedName("correctCount")
    private int correctCount;

    @SerializedName("wrongCount")
    private int wrongCount;

    @SerializedName("startedAt")
    @Nullable
    private String startedAt;

    @SerializedName("expiresAt")
    @Nullable
    private String expiresAt;

    @SerializedName("submittedAt")
    @Nullable
    private String submittedAt;

    public long getAttemptId() {
        return attemptId;
    }

    public long getTestId() {
        return testId;
    }

    public int getAttemptNo() {
        return attemptNo;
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

    @Nullable
    public String getStartedAt() {
        return startedAt;
    }

    @Nullable
    public String getExpiresAt() {
        return expiresAt;
    }

    @Nullable
    public String getSubmittedAt() {
        return submittedAt;
    }

    /** Diem (%) lam tron; 0 khi de khong co cau nao. */
    public int getPercent() {
        return totalQuestions == 0 ? 0 : Math.round(correctCount * 100f / totalQuestions);
    }
}
