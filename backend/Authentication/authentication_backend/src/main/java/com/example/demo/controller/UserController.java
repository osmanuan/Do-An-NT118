package com.example.demo.controller;

import com.example.demo.dto.ApiResponse;
import com.example.demo.dto.DeleteAccountRequest;
import com.example.demo.dto.UpdateProfileRequest;
import com.example.demo.dto.UserProfileResponse;
import com.example.demo.service.UserService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PutMapping("/me")
    public ResponseEntity<ApiResponse<UserProfileResponse>> updateProfile(
            @Valid @RequestBody UpdateProfileRequest request,
            Authentication authentication
    ) {
        Long userId = Long.parseLong(authentication.getName());

        UserProfileResponse updated = userService.updateProfile(userId, request);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Cập nhật hồ sơ thành công",
                        updated
                )
        );
    }

    @PatchMapping("/me")
    public ResponseEntity<ApiResponse<UserProfileResponse>> patchProfile(
            @Valid @RequestBody UpdateProfileRequest request,
            Authentication authentication
    ) {
        return updateProfile(request, authentication);
    }

    @DeleteMapping("/me")
    public ResponseEntity<ApiResponse<Void>> deleteAccount(
            @Valid @RequestBody DeleteAccountRequest request,
            Authentication authentication
    ) {

        // Lấy User ID từ JWT đã xác thực
        Long userId = Long.parseLong(
                authentication.getName()
        );

        userService.deleteAccount(userId, request);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Xóa tài khoản thành công",
                        null
                )
        );
    }
}
