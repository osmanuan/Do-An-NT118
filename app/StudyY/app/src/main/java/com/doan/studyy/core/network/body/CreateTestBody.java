package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;

import com.google.gson.annotations.SerializedName;

/** Body cua {@code POST /tests}: ten, mo ta (bat buoc) va thoi gian lam bai tinh bang giay. */
public final class CreateTestBody {

    @SerializedName("title")
    @NonNull
    private final String title;

    @SerializedName("description")
    @NonNull
    private final String description;

    @SerializedName("durationSeconds")
    private final int durationSeconds;

    public CreateTestBody(@NonNull String title, @NonNull String description, int durationSeconds) {
        this.title = title;
        this.description = description;
        this.durationSeconds = durationSeconds;
    }
}
