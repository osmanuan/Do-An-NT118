package com.doan.studyy.core.network.body;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * Body cua {@code PATCH /tests/{id}/questions/{qid}/options/{oid}} ({@code UpdateOptionRequest}).
 * Truong {@code null} bi bo qua khi serialize nen co the sua rieng noi dung hoac dap an dung.
 */
public final class UpdateOptionBody {

    @SerializedName("content")
    @Nullable
    private final String content;

    @SerializedName("correct")
    @Nullable
    private final Boolean correct;

    public UpdateOptionBody(@Nullable String content, @Nullable Boolean correct) {
        this.content = content;
        this.correct = correct;
    }

    @Nullable
    public String getContent() {
        return content;
    }

    @Nullable
    public Boolean getCorrect() {
        return correct;
    }
}
