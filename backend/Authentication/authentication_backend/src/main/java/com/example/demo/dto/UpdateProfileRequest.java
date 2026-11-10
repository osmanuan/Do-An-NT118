package com.example.demo.dto;

import jakarta.validation.constraints.Size;

/**
 * Yeu cau cap nhat thong tin ho so nguoi dung (PUT /api/v1/users/me).
 *
 * <p>Cac truong co the de null neu khong muon cap nhat truong do.
 * Neu truyen chuoi rong "" cho avatarUrl, he thong se xoa anh dai dien hien tai.
 */
public record UpdateProfileRequest(
        @Size(max = 100, message = "Tên không được vượt quá 100 ký tự")
        String firstName,

        @Size(max = 100, message = "Họ không được vượt quá 100 ký tự")
        String lastName,

        @Size(max = 512, message = "URL ảnh đại diện không được vượt quá 512 ký tự")
        String avatarUrl
) {
}
