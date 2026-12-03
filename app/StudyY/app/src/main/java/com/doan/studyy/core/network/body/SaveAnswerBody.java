package com.doan.studyy.core.network.body;

import com.google.gson.annotations.SerializedName;

/** Body cua {@code PUT /attempts/{id}/answer}. */
public final class SaveAnswerBody {

    @SerializedName("questionId")
    private final long questionId;

    @SerializedName("selectedOptionId")
    private final long selectedOptionId;

    public SaveAnswerBody(long questionId, long selectedOptionId) {
        this.questionId = questionId;
        this.selectedOptionId = selectedOptionId;
    }
}
