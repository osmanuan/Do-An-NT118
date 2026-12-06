package com.doan.studyy.core.network.body;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/** Body {@code POST /groups/{id}/join} va {@code /groups/join-by-code} (code chi khi vao bang ma). */
public final class JoinGroupBody {

    @SerializedName("code")
    private final String code;
    @SerializedName("password")
    private final String password;
    @SerializedName("displayName")
    private final String displayName;

    public JoinGroupBody(@Nullable String code, @Nullable String password,
                         @Nullable String displayName) {
        this.code = code;
        this.password = password;
        this.displayName = displayName;
    }
}
