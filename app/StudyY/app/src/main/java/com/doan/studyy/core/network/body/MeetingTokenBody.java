package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/** Body cua {@code POST /meetings/token}: ten phong (chu, so, - hoac _; toi da 64 ky tu). */
public final class MeetingTokenBody {

    @SerializedName("room")
    @NonNull
    private final String room;

    @SerializedName("displayName")
    @Nullable
    private final String displayName;

    public MeetingTokenBody(@NonNull String room, @Nullable String displayName) {
        this.room = room;
        this.displayName = displayName;
    }
}
