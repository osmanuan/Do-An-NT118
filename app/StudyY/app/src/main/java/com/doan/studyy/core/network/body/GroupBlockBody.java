package com.doan.studyy.core.network.body;

import com.google.gson.annotations.SerializedName;

/** Body {@code POST /groups/{id}/blocks}. */
public final class GroupBlockBody {

    @SerializedName("userId")
    private final long userId;

    public GroupBlockBody(long userId) {
        this.userId = userId;
    }
}
