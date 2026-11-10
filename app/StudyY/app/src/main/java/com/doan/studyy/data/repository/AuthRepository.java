package com.doan.studyy.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.network.ApiCall;
import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.core.network.ApiService;
import com.doan.studyy.core.network.TokenStore;
import com.doan.studyy.core.network.body.LoginBody;
import com.doan.studyy.core.network.body.RegisterBody;
import com.doan.studyy.core.utils.ValidationUtils;
import com.doan.studyy.data.local.pref.SessionManager;
import com.doan.studyy.data.model.AuthSession;
import com.doan.studyy.data.model.GoogleLoginResult;
import com.doan.studyy.data.model.GooglePhoneLinkResult;
import com.doan.studyy.data.model.GoogleRegisterResult;
import com.doan.studyy.data.model.RegisterResult;
import com.doan.studyy.data.model.TotpConfirmResult;
import com.doan.studyy.data.model.TotpSetup;
import com.doan.studyy.data.model.User;

import java.util.Map;

/**
 * Tang nghiep vu xac thuc: boc {@link ApiService} va them viec luu/xoa phien.
 *
 * <p>ViewModel chi lam viec voi lop nay, khong goi {@link ApiService} truc tiep,
 * de quy tac "dang nhap thi luu token, dang xuat thi xoa token" nam o mot cho.
 *
 * <pre>
 * AuthRepository.get().login("0901234567", "matkhau")
 *     .andThen(session -&gt; goToHome())
 *     .execute();
 * </pre>
 *
 * <p>Cac ham {@code login}, {@code refresh}, {@code loginWithGoogle},
 * {@code confirmGooglePhoneLink} tu luu token khi thanh cong nho
 * {@link #persist(ApiCall)}.
 */
public final class AuthRepository {

    private static volatile AuthRepository instanceAuth;

    private final ApiService api;
    private final TokenStore tokenStore;

    public AuthRepository(@NonNull ApiService api, @NonNull TokenStore tokenStore) {
        this.api = api;
        this.tokenStore = tokenStore;
    }

    /**
     * Repository dung chung cho app. Can {@link SessionManager} da duoc khoi tao
     * (xay ra trong {@code StudyYApplication.onCreate()}).
     */
    @NonNull
    public static AuthRepository get() {
        AuthRepository current = instanceAuth;
        if (current == null) {
            synchronized (AuthRepository.class) {
                current = instanceAuth;
                if (current == null) {
                    current = new AuthRepository(ApiClient.get().api(), SessionManager.get());
                    instanceAuth = current;
                }
            }
        }
        return current;
    }

    /** Dung cho test: thay repository dung chung. */
    public static void setInstanceForTest(@Nullable AuthRepository repository) {
        instanceAuth = repository;
    }

    // --------------------------------------------------------------- dang ky

    /**
     * {@code POST /auth/register} — tra ve secret TOTP de ve QR.
     *
     * <p>{@code email} la **bat buoc**: tu backend v0.6 no vua la dinh danh
     * dang nhap thu hai, vua de hien thi. Email khong duoc xac minh bang OTP.
     */
    @NonNull
    public ApiCall<RegisterResult> register(
            @NonNull String lastName,
            @NonNull String firstName,
            @NonNull String phoneNumber,
            @NonNull String email,
            @NonNull String password,
            @NonNull String confirmPassword,
            boolean acceptedTerms
    ) {
        RegisterBody body = new RegisterBody(
                lastName,
                firstName,
                phoneNumber,
                email,
                password,
                confirmPassword,
                acceptedTerms
        );
        return api.register(body);
    }

    /**
     * {@code POST /auth/totp/confirm} — kich hoat tai khoan va nhan 10 ma
     * khoi phuc (chi hien mot lan).
     */
    @NonNull
    public ApiCall<TotpConfirmResult> confirmTotp(@NonNull String phoneNumber, @NonNull String code) {
        return api.confirmTotp(phoneNumber, code);
    }

    /** {@code POST /auth/totp/setup} — cap lai secret khi chua kich hoat. */
    @NonNull
    public ApiCall<TotpSetup> setupTotp(@NonNull String phoneNumber, @NonNull String password) {
        return api.setupTotp(phoneNumber, password);
    }

    // -------------------------------------------------------------- dang nhap

    /**
     * {@code POST /auth/login} voi so dien thoai **hoac** email.
     *
     * <p>Backend phan giai dinh danh theo {@link ValidationUtils#isAllDigits}:
     * toan chu so la so dien thoai, con lai la email. Nho vay mot man hinh
     * dang nhap phuc vu ca hai ma nguoi dung khong phai chon che do.
     *
     * <p>Luu cap token vao {@link TokenStore} neu thanh cong, nen Fragment chi
     * can chuyen man hinh.
     */
    @NonNull
    public ApiCall<AuthSession> login(@NonNull String identifier, @NonNull String password) {
        String trimmed = identifier.trim();
        LoginBody body = ValidationUtils.isAllDigits(trimmed)
                ? LoginBody.byPhone(trimmed, password)
                : LoginBody.byEmail(trimmed, password);
        return persist(api.login(body));
    }

    /**
     * {@code POST /auth/refresh}. Thong thuong {@code ApiClient} tu goi khi gap
     * 401; ham nay danh cho truong hop ViewModel muon chu dong gia han.
     */
    @NonNull
    public ApiCall<AuthSession> refresh(@NonNull String refreshToken) {
        return persist(api.refresh(refreshToken));
    }

    /**
     * {@code POST /auth/logout}. Luon xoa token cuc bo du server co phan hoi
     * thanh cong hay khong — nguoi dung bam "Dang xuat" thi phai thoat ngay.
     */
    @NonNull
    public ApiCall<Void> logout() {
        String refreshToken = tokenStore.getRefreshToken();
        if (refreshToken == null || refreshToken.isEmpty()) {
            tokenStore.clear();
            return ApiCall.completed(null);
        }
        return api.logout(refreshToken).andThenAlways(() -> tokenStore.clear());
    }

    /** {@code GET /auth/me} — ho so nguoi dung dang dang nhap. */
    @NonNull
    public ApiCall<User> me() {
        return api.me();
    }

    // --------------------------------------------------------------- mat khau

    /** {@code POST /auth/password/forgot} — luon thanh cong, khong lo tai khoan. */
    @NonNull
    public ApiCall<Void> forgotPassword(@NonNull String phoneNumber) {
        return api.forgotPassword(phoneNumber);
    }

    /** {@code POST /auth/password/reset} — dat lai bang ma TOTP hoac ma khoi phuc. */
    @NonNull
    public ApiCall<Void> resetPassword(
            @NonNull String phoneNumber,
            @NonNull String code,
            @NonNull String newPassword,
            @NonNull String confirmPassword
    ) {
        return api.resetPassword(phoneNumber, code, newPassword, confirmPassword);
    }

    /**
     * {@code POST /auth/password/change}. Backend thu hoi **moi phien**, nen
     * phai xoa token cuc bo sau khi thanh cong.
     */
    @NonNull
    public ApiCall<Void> changePassword(
            @NonNull String newPassword,
            @NonNull String confirmPassword,
            @Nullable String currentPassword
    ) {
        return api.changePassword(newPassword, confirmPassword, currentPassword)
                .andThen(ignored -> tokenStore.clear());
    }

    // ----------------------------------------------------------------- google

    /**
     * {@code POST /auth/oauth/google}. Tu luu token khi tai khoan da hoan tat.
     * Khi {@code onboardingRequired = true} thi khong co token de luu — app
     * phai di tiep theo {@code nextStep}.
     */
    @NonNull
    public ApiCall<GoogleLoginResult> loginWithGoogle(@NonNull String idToken) {
        return api.loginWithGoogle(idToken)
                .andThen(result -> {
                    if (result != null && result.hasSession()) {
                        tokenStore.saveSession(result.getSession());
                    }
                });
    }

    /** {@code POST /auth/oauth/google/phone} — gan so dien thoai, nhan QR. */
    @NonNull
    public ApiCall<GooglePhoneLinkResult> linkGooglePhone(
            @NonNull String linkToken,
            @NonNull String phoneNumber,
            @Nullable String lastName,
            @Nullable String firstName
    ) {
        return api.linkGooglePhone(linkToken, phoneNumber, lastName, firstName);
    }

    /** {@code POST /auth/oauth/google/phone/resume} — lay lai QR. */
    @NonNull
    public ApiCall<GooglePhoneLinkResult> resumeGooglePhoneLink(@NonNull String linkToken) {
        return api.resumeGooglePhoneLink(linkToken);
    }

    /**
     * {@code POST /auth/oauth/google/phone/confirm} — kich hoat tai khoan Google
     * va luu phien dang nhap that.
     */
    @NonNull
    public ApiCall<GoogleRegisterResult> confirmGooglePhoneLink(
            @NonNull String linkToken,
            @NonNull String code
    ) {
        return api.confirmGooglePhoneLink(linkToken, code)
                .andThen(result -> {
                    if (result != null && result.hasSession()) {
                        tokenStore.saveSession(result.getSession());
                    }
                });
    }

    // ------------------------------------------------------------- tai khoan

    /**
     * {@code PUT /users/me} — cap nhat ho so nguoi dung (ten, anh dai dien).
     */
    @NonNull
    public ApiCall<User> updateProfile(
            @Nullable String firstName,
            @Nullable String lastName,
            @Nullable String avatarUrl
    ) {
        return api.updateProfile(firstName, lastName, avatarUrl);
    }

    /** {@code DELETE /users/me} — xoa tai khoan va xoa phien cuc bo. */
    @NonNull
    public ApiCall<Void> deleteAccount(@Nullable String password) {
        return api.deleteAccount(password).andThen(ignored -> tokenStore.clear());
    }

    /** {@code GET /health}. */
    @NonNull
    public ApiCall<Map<String, Object>> health() {
        return api.health();
    }

    // --------------------------------------------------------------- trang thai

    public boolean isLoggedIn() {
        return tokenStore.isLoggedIn();
    }

    public boolean canRefresh() {
        return tokenStore.getRefreshToken() != null;
    }

    /** Xoa phien ngay lap tuc, khong goi server. Dung khi token bi tu choi. */
    public void clearSession() {
        tokenStore.clear();
    }

    // ----------------------------------------------------------------- helper

    /** Luu token cua ket qua {@link AuthSession} khi goi thanh cong. */
    @NonNull
    private ApiCall<AuthSession> persist(@NonNull ApiCall<AuthSession> call) {
        return call.andThen(session -> {
            if (session != null && !session.isEmpty()) {
                tokenStore.saveSession(session);
            }
        });
    }
}
