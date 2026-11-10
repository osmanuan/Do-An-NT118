package com.doan.studyy.core.network.body;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.Objects;

/**
 * Body cua {@code PUT /users/me} — cap nhat ho so nguoi dung.
 *
 * <p>Cac truong co the null neu khong muon cap nhat truong do.
 */
public final class UpdateProfileBody {

    @SerializedName("firstName")
    @Nullable
    private final String firstName;

    @SerializedName("lastName")
    @Nullable
    private final String lastName;

    @SerializedName("avatarUrl")
    @Nullable
    private final String avatarUrl;

    public UpdateProfileBody(
            @Nullable String firstName,
            @Nullable String lastName,
            @Nullable String avatarUrl
    ) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.avatarUrl = avatarUrl;
    }

    @Nullable
    public String getFirstName() {
        return firstName;
    }

    @Nullable
    public String getLastName() {
        return lastName;
    }

    @Nullable
    public String getAvatarUrl() {
        return avatarUrl;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof UpdateProfileBody)) return false;
        UpdateProfileBody that = (UpdateProfileBody) o;
        return Objects.equals(firstName, that.firstName)
                && Objects.equals(lastName, that.lastName)
                && Objects.equals(avatarUrl, that.avatarUrl);
    }

    @Override
    public int hashCode() {
        return Objects.hash(firstName, lastName, avatarUrl);
    }
}
