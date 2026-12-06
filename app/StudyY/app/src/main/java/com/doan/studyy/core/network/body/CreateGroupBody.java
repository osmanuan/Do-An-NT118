package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/** Body {@code POST /groups}. */
public final class CreateGroupBody {

    @SerializedName("name")
    private final String name;
    @SerializedName("description")
    private final String description;
    @SerializedName("maxMembers")
    private final Integer maxMembers;
    @SerializedName("password")
    private final String password;
    @SerializedName("displayName")
    private final String displayName;

    public CreateGroupBody(@NonNull String name, @Nullable String description,
                           @Nullable Integer maxMembers, @Nullable String password,
                           @Nullable String displayName) {
        this.name = name;
        this.description = description;
        this.maxMembers = maxMembers;
        this.password = password;
        this.displayName = displayName;
    }
}
