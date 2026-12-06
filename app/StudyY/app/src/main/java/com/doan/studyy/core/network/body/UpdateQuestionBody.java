package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;

import com.google.gson.annotations.SerializedName;

/** Body cua {@code PATCH /tests/{id}/questions/{qid}} ({@code UpdateQuestionRequest}). */
public final class UpdateQuestionBody {

    @SerializedName("content")
    @NonNull
    private final String content;

    public UpdateQuestionBody(@NonNull String content) {
        this.content = content;
    }

    @NonNull
    public String getContent() {
        return content;
    }
}
