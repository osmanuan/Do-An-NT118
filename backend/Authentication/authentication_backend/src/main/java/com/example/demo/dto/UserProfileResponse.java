package com.example.demo.dto;

/**
 * Thong tin ho so nguoi dung, dung cho GET /api/v1/auth/me
 * va man hinh Profile tren app.
 *
 * phoneNumber co the NULL trong mot khoang ngan: tai khoan Google vua
 * tao, chua lien ket so dien thoai. Binh thuong app chi nhan duoc
 * profile sau khi da lien ket xong.
 *
 * hasPassword = false voi tai khoan tao bang Google chua dat mat khau.
 * App dung co nay de hien "Dat mat khau" thay vi "Doi mat khau".
 */
public record UserProfileResponse(
        Long id,
        String phoneNumber,
        String email,
        String firstName,
        String lastName,
        String avatarUrl,
        boolean phoneVerified,
        boolean totpEnabled,
        boolean hasPassword
) {
}
