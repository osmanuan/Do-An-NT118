package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/** Thanh vien nhom, khop {@code MemberView}. */
public final class GroupMemberRemote {

    @SerializedName("userId")
    private long userId;

    @SerializedName("displayName")
    @Nullable
    private String displayName;

    @SerializedName("role")
    @Nullable
    private String role;

    @SerializedName("me")
    private boolean me;

    public long getUserId() {
        return userId;
    }

    @NonNull
    public String getDisplayName() {
        return displayName == null ? "" : displayName;
    }

    public boolean isOwner() {
        return GroupRemote.OWNER.equals(role);
    }

    public boolean isMe() {
        return me;
    }
}
