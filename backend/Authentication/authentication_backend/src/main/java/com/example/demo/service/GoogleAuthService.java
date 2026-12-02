package com.example.demo.service;

import com.example.demo.dto.GoogleAccount;
import com.example.demo.dto.GoogleLoginResponse;
import com.example.demo.dto.GooglePhoneLinkResponse;
import com.example.demo.dto.GoogleRegisterResponse;
import com.example.demo.dto.LoginResponse;
import com.example.demo.dto.TotpSetupResponse;
import com.example.demo.entity.User;
import com.example.demo.exception.AccountLockedException;
import com.example.demo.exception.EmailAlreadyUsedException;
import com.example.demo.exception.InvalidGoogleTokenException;
import com.example.demo.exception.NotFoundException;
import com.example.demo.repository.UserRepository;
import com.example.demo.util.Emails;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Dang nhap / dang ky bang Google (luong Credential Manager - Flow A).
 *
 * Toan bo luong gom 3 buoc, tach roi co chu dich:
 *
 *   1. POST /auth/oauth/google
 *      App gui ID token lay tu Google. Server xac minh chu ky, audience,
 *      issuer. Sau do:
 *        - da co tai khoan + da kich hoat -> tra phien dang nhap ngay
 *        - moi hoan toan                -> tao tai khoan "dang do dang",
 *                                          tra linkToken + nextStep=PHONE
 *        - dang do dang, chua co SDT    -> tra linkToken + nextStep=PHONE
 *        - dang do dang, da co SDT      -> tra linkToken + nextStep=TOTP
 *
 *   2. POST /auth/oauth/google/phone
 *      Gan so dien thoai (bat buoc theo nghiep vu), sinh secret TOTP
 *      va tra QR de nguoi dung quet.
 *
 *   3. POST /auth/oauth/google/phone/confirm
 *      Xac nhan ma 6 so -> kich hoat tai khoan + cap phien + ma khoi phuc.
 *
 * Khong buoc nao tin du lieu do client tu khai: danh tinh den tu ID
 * token da xac minh chu ky, con so dien thoai chi duoc chap nhan sau
 * khi nguoi dung chung minh quyen so huu bang ma TOTP.
 */
@Service
public class GoogleAuthService {

    /** Cung dinh dang so dien thoai voi luong dang ky thuong. */
    private static final Pattern PHONE_PATTERN =
            Pattern.compile("^0[35789]\\d{8}$");

    private final UserRepository userRepository;
    private final GoogleTokenVerifier tokenVerifier;
    private final JwtService jwtService;
    private final AuthService authService;
    private final TotpService totpService;
    private final TotpEnrollmentService totpEnrollmentService;
    private final RecoveryCodeService recoveryCodeService;

    public GoogleAuthService(
            UserRepository userRepository,
            GoogleTokenVerifier tokenVerifier,
            JwtService jwtService,
            AuthService authService,
            TotpService totpService,
            TotpEnrollmentService totpEnrollmentService,
            RecoveryCodeService recoveryCodeService
    ) {
        this.userRepository = userRepository;
        this.tokenVerifier = tokenVerifier;
        this.jwtService = jwtService;
        this.authService = authService;
        this.totpService = totpService;
        this.totpEnrollmentService = totpEnrollmentService;
        this.recoveryCodeService = recoveryCodeService;
    }

    // ==================================================================
    // Buoc 1: dang nhap / tao tai khoan
    // ==================================================================

    @Transactional
    public GoogleLoginResponse login(String idToken) {

        // Nem 401/503 neu token sai hoac may chu chua cau hinh
        GoogleTokenVerifier.GoogleIdentity identity =
                tokenVerifier.verify(idToken);

        if (!identity.emailVerified()) {
            throw new InvalidGoogleTokenException(
                    "Email Google chưa được xác minh"
            );
        }

        String googleEmail = Emails.normalize(identity.email());

        Optional<User> linkedByGoogle = userRepository
                .findByGoogleSubForUpdate(identity.subject());
        boolean linkedExistingEmailAccount = false;
        User user;

        if (linkedByGoogle.isPresent()) {
            user = linkedByGoogle.get();
        } else {
            Optional<User> existingByEmail = googleEmail == null
                    ? Optional.empty()
                    : userRepository.findByEmailIgnoreCaseForUpdate(googleEmail);

            if (existingByEmail.isPresent()) {
                user = existingByEmail.get();

                if (user.getGoogleSub() != null
                        && !identity.subject().equals(user.getGoogleSub())) {
                    throw new EmailAlreadyUsedException(
                            "Email Google này đã liên kết với tài khoản khác"
                    );
                }

                // Email da duoc Google xac minh la bang chung so huu danh tinh.
                // Lien ket vao tai khoan hien co va cap phien ngay, khong yeu cau
                // nguoi dung nhap lai mat khau cua tai khoan password.
                user.setGoogleSub(identity.subject());
                user.setAvatarUrl(identity.pictureUrl());
                userRepository.saveAndFlush(user);
                linkedExistingEmailAccount = true;
            } else {
                user = createPendingUser(identity, googleEmail);
            }
        }

        if (user.isLocked()) {
            throw new AccountLockedException(
                    "Tài khoản đã bị khóa. Vui lòng liên hệ quản trị viên."
            );
        }

        // Thong tin Google co the doi (doi ten, doi anh, doi email).
        // Cap nhat lai de trang ho so luon dung, nhung:
        //  - khong ghi de ten ma nguoi dung da tu sua sau khi lien ket SDT;
        //  - khong ghi de email neu email moi da thuoc tai khoan khac
        //    (email la dinh danh dang nhap nen phai duy nhat).
        if (user.getPhoneNumber() == null) {
            if (googleEmail != null
                    && !emailTakenByOther(googleEmail, user.getId())) {
                user.setEmail(googleEmail);
            }
            user.setAvatarUrl(identity.pictureUrl());
        }

        if (linkedExistingEmailAccount) {
            return new GoogleLoginResponse(
                    false,
                    "DONE",
                    null,
                    0,
                    toAccount(user),
                    authService.createSession(user)
            );
        }

        // Truong hop A: tai khoan da hoan tat dang ky
        if (!user.needsPhoneLink() && user.isPhoneVerified()) {
            return new GoogleLoginResponse(
                    false,
                    "DONE",
                    null,
                    0,
                    toAccount(user),
                    authService.createSession(user)
            );
        }

        // Truong hop B: con thieu buoc lien ket / xac minh
        String nextStep = user.needsPhoneLink() ? "PHONE" : "TOTP";

        return new GoogleLoginResponse(
                true,
                nextStep,
                jwtService.generatePhoneLinkToken(user),
                JwtService.LINK_TOKEN_MINUTES * 60,
                toAccount(user),
                null
        );
    }

    // ==================================================================
    // Buoc 2: gan so dien thoai
    // ==================================================================

    @Transactional
    public GooglePhoneLinkResponse linkPhone(
            String linkToken,
            String phoneNumber,
            String lastName,
            String firstName
    ) {

        User user = requireLinkUser(linkToken);

        String phone = phoneNumber == null ? "" : phoneNumber.trim();

        if (!PHONE_PATTERN.matcher(phone).matches()) {
            throw new IllegalArgumentException(
                    "Số điện thoại không hợp lệ"
            );
        }

        // So dien thoai la dinh danh dang nhap: khong duoc trung.
        Optional<User> existing = userRepository.findByPhoneNumber(phone);

        if (existing.isPresent()
                && !existing.get().getId().equals(user.getId())) {
            throw new IllegalArgumentException(
                    "Số điện thoại đã được đăng ký"
            );
        }

        user.setPhoneNumber(phone);

        // Cho phep nguoi dung sua ten lay tu Google truoc khi luu.
        if (lastName != null && !lastName.isBlank()) {
            user.setLastName(lastName.trim());
        }
        if (firstName != null && !firstName.isBlank()) {
            user.setFirstName(firstName.trim());
        }

        TotpSetupResponse totp = totpEnrollmentService.issueSecret(user);

        // day la thay doi quan trong: bat buoc flush de rang buoc
        // UNIQUE tren phone_number duoc kiem tra trong transaction nay.
        userRepository.saveAndFlush(user);

        return new GooglePhoneLinkResponse(
                user.getId(),
                phone,
                totp
        );
    }

    // ==================================================================
    // Buoc 2b: lay lai QR khi nguoi dung thoat giua luc quet ma
    // ==================================================================

    @Transactional
    public GooglePhoneLinkResponse resumeTotp(String linkToken) {

        User user = requireLinkUser(linkToken);

        if (user.needsPhoneLink()) {
            throw new IllegalArgumentException(
                    "Bạn cần liên kết số điện thoại trước"
            );
        }

        // Da kich hoat roi thi khong duoc phep cap secret moi: lam vay
        // se vo hieu hoa ung dung Authenticator dang dung.
        if (user.isTotpEnabled()) {
            throw new IllegalArgumentException(
                    "Tài khoản đã bật xác thực hai lớp"
            );
        }

        TotpSetupResponse totp =
                totpEnrollmentService.issueSecret(user);

        userRepository.save(user);

        return new GooglePhoneLinkResponse(
                user.getId(),
                user.getPhoneNumber(),
                totp
        );
    }

    // ==================================================================
    // Buoc 3: xac nhan TOTP -> kich hoat tai khoan + cap phien
    // ==================================================================
    @Transactional
    public GoogleRegisterResponse confirmPhone(
            String linkToken,
            String code
    ) {

        User user = requireLinkUser(linkToken);

        if (user.needsPhoneLink()) {
            throw new IllegalArgumentException(
                    "Bạn cần liên kết số điện thoại trước"
            );
        }

        if (user.getTotpSecret() == null
                || user.getTotpSecret().isBlank()) {
            throw new IllegalArgumentException(
                    "Chưa có mã thiết lập xác thực hai lớp"
            );
        }

        if (user.isTotpEnabled()) {
            // Da kich hoat truoc do (vd bam gui 2 lan): cap lai phien.
            return new GoogleRegisterResponse(
                    authService.createSession(user),
                    true,
                    user.isPhoneVerified(),
                    List.of()
            );
        }

        if (totpService.isLocked(user)) {
            throw new IllegalArgumentException(
                    "Bạn đã nhập sai quá nhiều lần. Vui lòng thử lại sau."
            );
        }

        Long matchedStep = totpService.verifyCode(
                user.getTotpSecret(),
                code == null ? "" : code.trim()
        );

        if (matchedStep == null) {

            boolean locked = totpService.recordFailure(user);

            throw new IllegalArgumentException(
                    locked
                            ? "Bạn đã nhập sai quá nhiều lần. Vui lòng thử lại sau."
                            : "Mã xác thực không đúng"
            );
        }

        OffsetDateTime now = OffsetDateTime.now(java.time.ZoneOffset.UTC);

        user.setTotpEnabled(true);
        user.setTotpConfirmedAt(now);
        user.setPhoneVerified(true);

        totpService.clearFailures(user);

        List<String> recoveryCodes = recoveryCodeService.regenerate(user);

        userRepository.save(user);

        return new GoogleRegisterResponse(
                authService.createSession(user),
                true,
                true,
                recoveryCodes
        );
    }

    // ==================================================================
    // Tien ich
    // ==================================================================

    private User createPendingUser(
            GoogleTokenVerifier.GoogleIdentity identity,
            String email
    ) {

        // Kiem tra lai de tranh tao tai khoan trung neu request khong di qua
        // login() (vi du code noi bo goi truc tiep trong test/maintenance).
        if (email != null && userRepository.existsByEmailIgnoreCase(email)) {
            throw new EmailAlreadyUsedException(
                    "Email này đã được liên kết với một tài khoản khác"
            );
        }

        User user = new User();

        // Tai khoan Google khong co mat khau. Cot password_hash
        // duoc phep NULL (xem database/schema.sql).
        user.setPasswordHash(null);

        user.setGoogleSub(identity.subject());
        user.setEmail(email);
        user.setAvatarUrl(identity.pictureUrl());

        user.setLastName(orDefault(identity.familyName(), ""));
        user.setFirstName(orDefault(
                identity.givenName(),
                nameFromEmail(email)
        ));

        user.setPhoneNumber(null);
        user.setPhoneVerified(false);
        user.setTotpEnabled(false);

        try {
            return userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            // Hai lan dang nhap Google dong thoi cho cung sub/email.
            throw new EmailAlreadyUsedException(
                    "Tài khoản Google hoặc email này vừa được liên kết. Vui lòng thử lại."
            );
        }
    }

    /** True neu email da thuoc mot tai khoan khac (khac userId). */
    private boolean emailTakenByOther(String email, Long userId) {
        return userRepository.findByEmailIgnoreCase(email)
                .filter(other -> !other.getId().equals(userId))
                .isPresent();
    }

    /**
     * Doc linkToken va tra ve tai khoan tuong ung.
     * Token het han / sai chu ky -> 401.
     */
    private User requireLinkUser(String linkToken) {

        if (linkToken == null || linkToken.isBlank()) {
            throw new InvalidGoogleTokenException(
                    "Phiên liên kết không hợp lệ hoặc đã hết hạn"
            );
        }

        Long userId;

        try {
            Claims claims = jwtService.validatePhoneLinkToken(linkToken);
            userId = Long.parseLong(claims.getSubject());
        } catch (JwtException | IllegalArgumentException ex) {
            throw new InvalidGoogleTokenException(
                    "Phiên liên kết không hợp lệ hoặc đã hết hạn"
            );
        }

        User user = userRepository
                .findByIdForUpdate(userId)
                .orElseThrow(() -> new NotFoundException(
                        "Không tìm thấy người dùng"
                ));

        if (user.isLocked()) {
            throw new AccountLockedException(
                    "Tài khoản đã bị khóa. Vui lòng liên hệ quản trị viên."
            );
        }

        if (user.getGoogleSub() == null) {
            // Token dung cho tai khoan khong phai Google: tu choi.
            throw new InvalidGoogleTokenException(
                    "Phiên liên kết không hợp lệ hoặc đã hết hạn"
            );
        }

        return user;
    }

    private static GoogleAccount toAccount(User user) {

        return new GoogleAccount(
                user.getId(),
                (user.getLastName() == null ? "" : user.getLastName())
                        + " "
                        + (user.getFirstName() == null ? "" : user.getFirstName()),
                user.getEmail(),
                user.getPhoneNumber(),
                user.getAvatarUrl()
        );
    }

    private static String orDefault(String value, String fallback) {

        return value == null || value.isBlank() ? fallback : value.trim();
    }

    /** Lay phan truoc @ cua email lam ten tam khi Google khong tra ve ten. */
    private static String nameFromEmail(String email) {

        if (email == null || email.isBlank()) {
            return "StudyY";
        }

        int at = email.indexOf('@');

        String local = at > 0 ? email.substring(0, at) : email;

        return local.isBlank() ? "StudyY" : local;
    }
}
