package com.example.demo.service;

import com.example.demo.dto.RegisterRequest;
import com.example.demo.dto.RegisterResponse;
import com.example.demo.dto.LoginRequest;
import com.example.demo.dto.LoginResponse;
import com.example.demo.dto.RefreshRequest;
import com.example.demo.dto.UserProfileResponse;

import com.example.demo.entity.AuthSession;
import com.example.demo.entity.RefreshToken;

import com.example.demo.entity.User;

import com.example.demo.repository.UserRepository;
import com.example.demo.repository.AuthSessionRepository;
import com.example.demo.repository.RefreshTokenRepository;

import com.example.demo.exception.AccountLockedException;
import com.example.demo.exception.InvalidCredentialsException;
import com.example.demo.exception.PhoneNotVerifiedException;
import com.example.demo.exception.InvalidRefreshTokenException;
import com.example.demo.util.Emails;

import org.springframework.dao.DataIntegrityViolationException;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    private final AuthSessionRepository authSessionRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final RefreshTokenService refreshTokenService;
    private final TotpService totpService;
    private final TotpEnrollmentService totpEnrollmentService;

    public AuthService(
            UserRepository userRepository,
            JwtService jwtService,
            AuthSessionRepository authSessionRepository,
            RefreshTokenRepository refreshTokenRepository,
            RefreshTokenService refreshTokenService,
            TotpService totpService,
            TotpEnrollmentService totpEnrollmentService
    ) {
        this.userRepository = userRepository;
        this.jwtService = jwtService;

        this.authSessionRepository = authSessionRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.refreshTokenService = refreshTokenService;
        this.totpService = totpService;
        this.totpEnrollmentService = totpEnrollmentService;

        this.passwordEncoder = new BCryptPasswordEncoder();
    }


    @Transactional
    public RegisterResponse register(RegisterRequest request) {

        if (!request.acceptedTerms()) {
            throw new IllegalArgumentException(
                    "Bạn chưa chấp nhận điều khoản sử dụng"
            );
        }

        if (!request.password().equals(request.confirmPassword())) {
            throw new IllegalArgumentException(
                    "Mật khẩu xác nhận không khớp"
            );
        }

        // Kiểm tra giới hạn 72 byte của BCrypt
        int passwordBytes = request.password()
                .getBytes(StandardCharsets.UTF_8).length;

        if (passwordBytes > 72) {
            throw new IllegalArgumentException(
                    "Mật khẩu vượt quá 72 byte"
            );
        }

        String email = Emails.normalize(request.email());

        if (!Emails.isValid(email)) {
            throw new IllegalArgumentException("Email không hợp lệ");
        }

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException(
                    "Email đã được đăng ký"
            );
        }

        if (userRepository.existsByPhoneNumber(request.phoneNumber())) {
            throw new IllegalArgumentException(
                    "Số điện thoại đã được đăng ký"
            );
        }

        User user = new User();

        user.setLastName(request.lastName());
        user.setFirstName(request.firstName());
        user.setPhoneNumber(request.phoneNumber());
        user.setEmail(email);
        user.setPhoneVerified(false);

        String hashedPassword =
                passwordEncoder.encode(request.password());

        user.setPasswordHash(hashedPassword);

        // Sinh secret TOTP ngay khi dang ky de app quet QR.
        // Tai khoan chi duoc coi la da xac minh sau khi
        // POST /auth/totp/confirm thanh cong.
        String totpSecret = totpService.generateSecret();
        user.setTotpSecret(totpSecret);
        user.setTotpEnabled(false);

        // saveAndFlush de rang buoc UNIQUE (phone_number, lower(email))
        // duoc kiem tra ngay trong transaction nay, thay vi luc commit.
        User savedUser;

        try {
            savedUser = userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            // Hai request dong thoi cung email / so dien thoai: request
            // den sau bi rang buoc DB tu choi. Tra 400 thay vi 500.
            throw new IllegalArgumentException(
                    "Email hoặc số điện thoại đã được đăng ký"
            );
        }

        return new RegisterResponse(
                savedUser.getId(),
                savedUser.getPhoneNumber(),
                savedUser.getEmail(),
                savedUser.isPhoneVerified(),
                true,
                totpEnrollmentService.toSetupResponse(
                        savedUser,
                        totpSecret
                )
        );
    }


    @Transactional
    public LoginResponse login(LoginRequest request) {

        // Xác thực thông tin đăng nhập
        User user = validateLoginCredentials(request);

        return createSession(user);
    }

    /**
     * Tao phien dang nhap + cap token cho mot tai khoan da duoc
     * xac thuc bang bat ky cach nao (mat khau hoac Google).
     */
    @Transactional
    public LoginResponse createSession(User user) {

        OffsetDateTime now =
                OffsetDateTime.now(ZoneOffset.UTC);

        // Tạo phiên đăng nhập
        AuthSession session = new AuthSession();

        session.setUser(user);
        session.setExpiresAt(now.plusDays(7));

        AuthSession savedSession =
                authSessionRepository.save(session);

        String refreshToken =
                refreshTokenService.generateRefreshToken();

        String tokenHash =
                refreshTokenService.hashRefreshToken(refreshToken);

        // Tạo bản ghi Refresh Token
        RefreshToken tokenEntity = new RefreshToken();

        tokenEntity.setSession(savedSession);
        tokenEntity.setTokenHash(tokenHash);
        tokenEntity.setExpiresAt(now.plusDays(7));

        refreshTokenRepository.save(tokenEntity);

        String accessToken =
                jwtService.generateAccessToken(
                        user,
                        savedSession.getId()
                );

        return new LoginResponse(
                accessToken,
                refreshToken,
                "Bearer",
                900
        );
    }



    private User validateLoginCredentials(LoginRequest request) {

        String identifier = Emails.normalize(request.resolvedIdentifier());

        if (identifier == null || identifier.isEmpty()) {
            throw new IllegalArgumentException(
                    "Vui lòng nhập số điện thoại hoặc email"
            );
        }

        // Phan giai dinh danh: co '@' -> email, nguoc lai -> so dien thoai.
        // Chi tiet nao sai deu tra cung mot thong bao de khong lo
        // tai khoan nao co ton tai.
        Optional<User> found;

        if (Emails.looksLikeEmail(identifier)) {
            found = userRepository.findByEmailIgnoreCase(identifier);
        } else {
            found = userRepository.findByPhoneNumber(identifier);
        }

        User user = found.orElseThrow(() ->
                new InvalidCredentialsException(
                        "Số điện thoại/email hoặc mật khẩu không chính xác"
                )
        );

        if (request.password()
                .getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new InvalidCredentialsException(
                    "Số điện thoại/email hoặc mật khẩu không chính xác"
            );
        }

        // Tai khoan tao bang Google co the chua dat mat khau.
        // Khong duoc de BCrypt nem IllegalArgumentException (-> 500),
        // va cung khong duoc tiet lo tai khoan do co ton tai hay khong.
        if (user.getPasswordHash() == null
                || !passwordEncoder.matches(
                        request.password(),
                        user.getPasswordHash()
                )) {
            throw new InvalidCredentialsException(
                    "Số điện thoại/email hoặc mật khẩu không chính xác"
            );
        }

        if (user.isLocked()) {
            throw new AccountLockedException(
                    "Tài khoản đã bị khóa. Vui lòng liên hệ quản trị viên."
            );
        }

        if (!user.isPhoneVerified()) {
            throw new PhoneNotVerifiedException(
                    "Số điện thoại chưa được xác minh"
            );
        }

        return user;
    }


    @Transactional
    public LoginResponse refresh(RefreshRequest request) {

        String tokenHash = refreshTokenService
                .hashRefreshToken(request.refreshToken());

        // Tìm token trong PostgreSQL
        RefreshToken oldToken = refreshTokenRepository
                .findByTokenHash(tokenHash)
                .orElseThrow(() -> new InvalidRefreshTokenException(
                        "Refresh Token không hợp lệ hoặc đã hết hạn"
                ));

        OffsetDateTime now =
                OffsetDateTime.now(ZoneOffset.UTC);

        AuthSession session = oldToken.getSession();

        if (oldToken.getRevokedAt() != null
                || !now.isBefore(oldToken.getExpiresAt())
                || session.getRevokedAt() != null
                || !now.isBefore(session.getExpiresAt())) {

            throw new InvalidRefreshTokenException(
                    "Refresh Token không hợp lệ hoặc đã hết hạn"
            );
        }

        if (session.getUser().isLocked()) {
            throw new AccountLockedException(
                    "Tài khoản đã bị khóa. Vui lòng liên hệ quản trị viên."
            );
        }

        //  Thu hồi Refresh Token cũ
        oldToken.setRevokedAt(now);

        // Gia hạn phiên đăng nhập
        OffsetDateTime newExpiration = now.plusDays(7);
        session.setExpiresAt(newExpiration);

        String newRefreshToken =
                refreshTokenService.generateRefreshToken();

        RefreshToken newToken = new RefreshToken();

        newToken.setSession(session);
        newToken.setTokenHash(
                refreshTokenService.hashRefreshToken(
                        newRefreshToken
                )
        );
        newToken.setExpiresAt(newExpiration);

        refreshTokenRepository.save(newToken);

        //  Cấp Access Token mới
        String newAccessToken =
                jwtService.generateAccessToken(
                        session.getUser(),
                        session.getId()
                );

                return new LoginResponse(
                newAccessToken,
                newRefreshToken,
                "Bearer",
                900
        );
    }

    @Transactional
    public void logout(RefreshRequest request) {

        String tokenHash = refreshTokenService
                .hashRefreshToken(request.refreshToken());

        RefreshToken token = refreshTokenRepository
                .findByTokenHash(tokenHash)
                .orElseThrow(() -> new InvalidRefreshTokenException(
                        "Refresh Token không hợp lệ hoặc đã hết hạn"
                ));

        OffsetDateTime now =
                OffsetDateTime.now(ZoneOffset.UTC);

        AuthSession session = token.getSession();
        if (token.getRevokedAt() != null
                || !now.isBefore(token.getExpiresAt())
                || session.getRevokedAt() != null
                || !now.isBefore(session.getExpiresAt())) {

            throw new InvalidRefreshTokenException(
                    "Refresh Token không hợp lệ hoặc đã hết hạn"
            );
        }
        // Thu hồi Refresh Token
        token.setRevokedAt(now);

        // Thu hồi phiên đăng nhập
        session.setRevokedAt(now);
    }

    /**
     * Thong tin ho so cho man hinh Profile cua app.
     */
    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(Long userId) {

        User user = userRepository
                .findById(userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Tài khoản không hợp lệ"
                ));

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


}
