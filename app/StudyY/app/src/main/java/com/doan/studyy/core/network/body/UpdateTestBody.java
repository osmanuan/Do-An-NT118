package com.doan.studyy.core.network.body;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * Body cua {@code PATCH /tests/{id}} ({@code UpdateTestRequest}).
 * Truong {@code null} duoc {@code GsonFactory} bo qua khi serialize de ho tro cap nhat tung phan.
 */
public final class UpdateTestBody {

    @SerializedName("title")
    @Nullable
    private final String title;

    @SerializedName("description")
    @Nullable
    private final String description;

    @SerializedName("durationSeconds")
    @Nullable
    private final Integer durationSeconds;

    @SerializedName("shuffleQuestions")
    @Nullable
    private final Boolean shuffleQuestions;

    @SerializedName("shuffleAnswers")
    @Nullable
    private final Boolean shuffleAnswers;

    @SerializedName("showResults")
    @Nullable
    private final Boolean showResults;

    public UpdateTestBody(
            @Nullable String title,
            @Nullable String description,
            @Nullable Integer durationSeconds
    ) {
        this(title, description, durationSeconds, null, null, null);
    }

    public UpdateTestBody(
            @Nullable String title,
            @Nullable String description,
            @Nullable Integer durationSeconds,
            @Nullable Boolean shuffleQuestions,
            @Nullable Boolean shuffleAnswers,
            @Nullable Boolean showResults
    ) {
        // Server bat 1..N ky tu; chuoi rong phai coi la "khong sua" (null), khong gui len.
        this.title = blankToNull(title);
        this.description = blankToNull(description);
        this.durationSeconds = durationSeconds;
        this.shuffleQuestions = shuffleQuestions;
        this.shuffleAnswers = shuffleAnswers;
        this.showResults = showResults;
    }

    @Nullable
    private static String blankToNull(@Nullable String value) {
        return value == null || value.trim().isEmpty() ? null : value;
    }

    @Nullable
    public String getTitle() {
        return title;
    }

    @Nullable
    public String getDescription() {
        return description;
    }

    @Nullable
    public Integer getDurationSeconds() {
        return durationSeconds;
    }

    @Nullable
    public Boolean getShuffleQuestions() {
        return shuffleQuestions;
    }

    @Nullable
    public Boolean getShuffleAnswers() {
        return shuffleAnswers;
    }

    @Nullable
    public Boolean getShowResults() {
        return showResults;
    }
}
