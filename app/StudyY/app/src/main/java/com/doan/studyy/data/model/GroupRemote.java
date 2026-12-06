package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/** Mot nhom hoc, khop {@code GroupView} cua Group service. */
public final class GroupRemote {

    public static final String OWNER = "OWNER";

    @SerializedName("id")
    private long id;

    /** Chi co khi minh la thanh vien. */
    @SerializedName("code")
    @Nullable
    private String code;

    @SerializedName("name")
    @Nullable
    private String name;

    @SerializedName("description")
    @Nullable
    private String description;

    @SerializedName("maxMembers")
    private int maxMembers;

    @SerializedName("memberCount")
    private long memberCount;

    @SerializedName("hasPassword")
    private boolean hasPassword;

    @SerializedName("joined")
    private boolean joined;

    @SerializedName("role")
    @Nullable
    private String role;

    public long getId() {
        return id;
    }

    @Nullable
    public String getCode() {
        return code;
    }

    @NonNull
    public String getName() {
        return name == null ? "" : name;
    }

    @NonNull
    public String getDescription() {
        return description == null ? "" : description;
    }

    public int getMaxMembers() {
        return maxMembers;
    }

    public long getMemberCount() {
        return memberCount;
    }

    public boolean hasPassword() {
        return hasPassword;
    }

    public boolean isJoined() {
        return joined;
    }

    public boolean isOwner() {
        return OWNER.equals(role);
    }

    public boolean isFull() {
        return memberCount >= maxMembers;
    }
}
