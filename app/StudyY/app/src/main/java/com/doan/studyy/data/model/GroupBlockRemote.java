package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/** Nguoi bi chan khoi nhom, khop {@code BlockView}. */
public final class GroupBlockRemote {

    @SerializedName("userId")
    private long userId;

    @SerializedName("userName")
    @Nullable
    private String userName;

    public long getUserId() {
        return userId;
    }

    @NonNull
    public String getUserName() {
        return userName == null ? "" : userName;
    }
}
