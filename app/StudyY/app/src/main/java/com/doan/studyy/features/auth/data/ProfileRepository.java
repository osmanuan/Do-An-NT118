package com.doan.studyy.features.auth.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.base.BaseRepository;
import com.doan.studyy.core.network.ApiCall;
import com.doan.studyy.data.model.User;

public class ProfileRepository extends BaseRepository {

    public ProfileRepository() {
        super();
    }

    /**
     * Lấy thông tin hồ sơ người dùng đang đăng nhập (GET /auth/me)
     */
    @NonNull
    public ApiCall<User> getProfile() {
        return com.doan.studyy.data.repository.AuthRepository.get().me();
    }

    /**
     * Cập nhật thông tin hồ sơ người dùng (PUT /users/me)
     */
    @NonNull
    public ApiCall<User> updateProfile(@Nullable String firstName, @Nullable String lastName, @Nullable String avatarUrl) {
        return com.doan.studyy.data.repository.AuthRepository.get().updateProfile(firstName, lastName, avatarUrl);
    }

    /**
     * Đăng xuất tài khoản hiện tại và xóa token cục bộ (POST /auth/logout)
     */
    @NonNull
    public ApiCall<Void> logout() {
        return com.doan.studyy.data.repository.AuthRepository.get().logout();
    }

    /**
     * Đổi mật khẩu khi đang đăng nhập (POST /auth/password/change)
     */
    @NonNull
    public ApiCall<Void> changePassword(
            @NonNull String newPassword,
            @NonNull String confirmPassword,
            @Nullable String currentPassword
    ) {
        return com.doan.studyy.data.repository.AuthRepository.get()
                .changePassword(newPassword, confirmPassword, currentPassword);
    }

    /**
     * Xóa vĩnh viễn tài khoản đang đăng nhập (DELETE /users/me)
     */
    @NonNull
    public ApiCall<Void> deleteAccount(@Nullable String password) {
        return com.doan.studyy.data.repository.AuthRepository.get()
                .deleteAccount(password);
    }
}
