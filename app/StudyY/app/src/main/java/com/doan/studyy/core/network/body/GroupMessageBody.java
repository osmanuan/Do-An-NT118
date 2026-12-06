package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;

import com.google.gson.annotations.SerializedName;

/** Body {@code POST /groups/{id}/messages}. */
public final class GroupMessageBody {

    @SerializedName("content")
    private final String content;

    public GroupMessageBody(@NonNull String content) {
        this.content = content;
    }
}
