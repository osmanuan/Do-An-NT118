package com.example.demo.service;

import com.example.demo.dto.DeleteAccountRequest;
import com.example.demo.dto.UpdateProfileRequest;
import com.example.demo.dto.UserProfileResponse;
import com.example.demo.entity.User;
import com.example.demo.repository.AuthSessionRepository;
import com.example.demo.repository.RecoveryCodeRepository;
import com.example.demo.repository.RefreshTokenRepository;
import com.example.demo.repository.UserRepository;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final AuthSessionRepository authSessionRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final RecoveryCodeRepository recoveryCodeRepository;

    private final BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    public UserService(
            UserRepository userRepository,
            AuthSessionRepository authSessionRepository,
            RefreshTokenRepository refreshTokenRepository,
            RecoveryCodeRepository recoveryCodeRepository
    ) {
        this.userRepository = userRepository;
        this.authSessionRepository = authSessionRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.recoveryCodeRepository = recoveryCodeRepository;
    }

    @Transactional
    public UserProfileResponse updateProfile(
            Long userId,
            UpdateProfileRequest request
    ) {
        User user = userRepository
                .findByIdForUpdate(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Tài khoản không hợp lệ"
                        )
                );

        if (request.firstName() != null) {
            String trimmed = request.firstName().trim();
            if (trimmed.isEmpty()) {
                throw new IllegalArgumentException("Tên không được để trống");
            }
            user.setFirstName(trimmed);
        }

        if (request.lastName() != null) {
            String trimmed = request.lastName().trim();
            if (trimmed.isEmpty()) {
                throw new IllegalArgumentException("Họ không được để trống");
            }
            user.setLastName(trimmed);
        }

        if (request.avatarUrl() != null) {
            String trimmed = request.avatarUrl().trim();
            user.setAvatarUrl(trimmed.isEmpty() ? null : trimmed);
        }

        userRepository.save(user);

        return new UserProfileResponse(
                user.getId(),
                user.getPhoneNumber(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                user.getAvatarUrl(),
                user.isPhoneVerified(),
                user.isTotpEnabled(),
                user.getPasswordHash() != null
        );
    }

    @Transactional
    public void deleteAccount(
            Long userId,
            DeleteAccountRequest request
    ) {

        // Tìm và khóa tài khoản
        User user = userRepository
                .findByIdForUpdate(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Tài khoản không hợp lệ"
                        )
                );

        // Tai khoan tao bang Google co the chua dat mat khau
        // (password_hash = NULL). Khi do khong co gi de doi chieu va
        // phien hien tai da du tham quyen (giong buoc dat mat khau lan
        // dau o /auth/password/change).
        if (user.getPasswordHash() != null
                && !passwordEncoder.matches(
                        request.password(),
                        user.getPasswordHash()
                )) {
            throw new IllegalArgumentException(
                    "Mật khẩu xác nhận không chính xác"
            );
        }

        // Xóa tường minh theo thứ tự phụ thuộc để không phụ thuộc
        // vào ON DELETE CASCADE của từng loại database.
        refreshTokenRepository.deleteAllByUserId(userId);
        authSessionRepository.deleteAllByUserId(userId);
        recoveryCodeRepository.deleteAllByUser_Id(userId);

        userRepository.delete(user);

        // Thực thi DELETE trong transaction
        userRepository.flush();
    }
}
