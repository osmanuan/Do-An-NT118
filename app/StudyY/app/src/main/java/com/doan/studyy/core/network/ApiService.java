package com.doan.studyy.core.network;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.network.body.ChangePasswordBody;
import com.doan.studyy.core.network.body.DeleteAccountBody;
import com.doan.studyy.core.network.body.ForgotPasswordBody;
import com.doan.studyy.core.network.body.GoogleLoginBody;
import com.doan.studyy.core.network.body.GooglePhoneConfirmBody;
import com.doan.studyy.core.network.body.GooglePhoneLinkBody;
import com.doan.studyy.core.network.body.LoginBody;
import com.doan.studyy.core.network.body.RefreshTokenBody;
import com.doan.studyy.core.network.body.RegisterBody;
import com.doan.studyy.core.network.body.ResetPasswordBody;
import com.doan.studyy.core.network.body.StartStudySessionBody;
import com.doan.studyy.core.network.body.TotpConfirmBody;
import com.doan.studyy.core.network.body.TotpSetupBody;
import com.doan.studyy.core.network.body.UpdateProfileBody;
import com.doan.studyy.data.model.AuthSession;
import com.doan.studyy.data.model.GoogleLoginResult;
import com.doan.studyy.data.model.GooglePhoneLinkResult;
import com.doan.studyy.data.model.GoogleRegisterResult;
import com.doan.studyy.data.model.RegisterResult;
import com.doan.studyy.data.model.StudyActivityType;
import com.doan.studyy.data.model.StudySession;
import com.doan.studyy.data.model.TotpConfirmResult;
import com.doan.studyy.data.model.TotpSetup;
import com.doan.studyy.data.model.User;

import java.util.Map;

/**
 * Facade cua tang network: moi phuong thuc tao mot {@link ApiCall} da cau hinh
 * san nhung chua gui.
 *
 * <p>Vi sao can lop nay thay vi goi thang {@link StudyYApi}: {@link ApiCall}
 * can biet endpoint nao can token va endpoint nao **phai** co {@code data},
 * de phan biet "server khong tra du lieu" (loi) voi "endpoint khong co du lieu
 * tra ve" (binh thuong, vi du {@code /study-sessions/active} tra 204).
 *
 * <p>ViewModel chi lam viec voi lop nay, khong goi {@link StudyYApi} truc tiep,
 * de quy tac "dang nhap thi luu token, dang xuat thi xoa token" nam o mot cho.
 */
public final class ApiService {

    private final StudyYApi api;

    ApiService(@NonNull ApiClient client, @NonNull StudyYApi api) {
        this.api = api;
    }

    // ================================================================ dang ky

    /** {@code POST /auth/register} — tra ve secret TOTP de ve QR. */
    @NonNull
    public ApiCall<RegisterResult> register(@NonNull RegisterBody body) {
        return call("POST auth/register", false, true, () -> api.register(body));
    }

    /** {@code POST /auth/totp/setup} — cap lai secret khi chua kich hoat. */
    @NonNull
    public ApiCall<TotpSetup> setupTotp(@NonNull String phoneNumber, @NonNull String password) {
        TotpSetupBody body = new TotpSetupBody(phoneNumber, password);
        return call("POST auth/totp/setup", false, true, () -> api.setupTotp(body));
    }

    /** {@code POST /auth/totp/confirm} — kich hoat tai khoan, nhan ma khoi phuc. */
    @NonNull
    public ApiCall<TotpConfirmResult> confirmTotp(@NonNull String phoneNumber, @NonNull String code) {
        TotpConfirmBody body = new TotpConfirmBody(phoneNumber, code);
        return call("POST auth/totp/confirm", false, true, () -> api.confirmTotp(body));
    }

    // ============================================================== dang nhap

    /**
     * {@code POST /auth/login} bang so dien thoai.
     *
     * <p>Neu nguoi dung nhap email, dung {@link #loginByEmail(String, String)}.
     */
    @NonNull
    public ApiCall<AuthSession> login(@NonNull String phoneNumber, @NonNull String password) {
        return login(LoginBody.byPhone(phoneNumber, password));
    }

    /** {@code POST /auth/login} voi body bat ky (email hoac so). */
    @NonNull
    public ApiCall<AuthSession> login(@NonNull LoginBody body) {
        return call("POST auth/login", false, true, () -> api.login(body));
    }

    /** {@code POST /auth/refresh} — doi refresh token lay cap moi. */
    @NonNull
    public ApiCall<AuthSession> refresh(@NonNull String refreshToken) {
        RefreshTokenBody body = new RefreshTokenBody(refreshToken);
        return call("POST auth/refresh", false, true, () -> api.refresh(body));
    }

    /**
     * {@code POST /auth/logout} — thu hoi refresh token.
     *
     * <p>Khong can Bearer: endpoint xac dinh phien bang chinh refresh token
     * trong body, nen dang xuat van chay khi access token da het han.
     */
    @NonNull
    public ApiCall<Void> logout(@NonNull String refreshToken) {
        RefreshTokenBody body = new RefreshTokenBody(refreshToken);
        return call("POST auth/logout", false, false, () -> api.logout(body));
    }

    /** {@code GET /auth/me} — ho so nguoi dung dang dang nhap. */
    @NonNull
    public ApiCall<User> me() {
        return call("GET auth/me", true, true, api::me);
    }

    // ================================================================ mat khau

    /** {@code POST /auth/password/forgot} — luon 200, khong lo tai khoan. */
    @NonNull
    public ApiCall<Void> forgotPassword(@NonNull String phoneNumber) {
        ForgotPasswordBody body = new ForgotPasswordBody(phoneNumber);
        return call("POST auth/password/forgot", false, false, () -> api.forgotPassword(body));
    }

    /** {@code POST /auth/password/reset} — dat lai bang ma TOTP / ma khoi phuc. */
    @NonNull
    public ApiCall<Void> resetPassword(
            @NonNull String phoneNumber,
            @NonNull String code,
            @NonNull String newPassword,
            @NonNull String confirmPassword
    ) {
        ResetPasswordBody body = new ResetPasswordBody(
                phoneNumber, code, newPassword, confirmPassword);
        return call("POST auth/password/reset", false, false, () -> api.resetPassword(body));
    }

    /** {@code POST /auth/password/change} — doi (hoac dat lan dau) mat khau. */
    @NonNull
    public ApiCall<Void> changePassword(
            @NonNull String newPassword,
            @NonNull String confirmPassword,
            @Nullable String currentPassword
    ) {
        ChangePasswordBody body = new ChangePasswordBody(
                newPassword, confirmPassword, currentPassword);
        return call("POST auth/password/change", true, false, () -> api.changePassword(body));
    }

    // ================================================================== google

    /** {@code POST /auth/oauth/google} — doi Google ID token thanh phien StudyY. */
    @NonNull
    public ApiCall<GoogleLoginResult> loginWithGoogle(@NonNull String idToken) {
        GoogleLoginBody body = new GoogleLoginBody(idToken);
        return call("POST auth/oauth/google", false, true, () -> api.loginWithGoogle(body));
    }

    /** {@code POST /auth/oauth/google/phone} — gan so dien thoai, nhan QR. */
    @NonNull
    public ApiCall<GooglePhoneLinkResult> linkGooglePhone(
            @NonNull String linkToken,
            @NonNull String phoneNumber,
            @Nullable String lastName,
            @Nullable String firstName
    ) {
        GooglePhoneLinkBody body =
                GooglePhoneLinkBody.link(linkToken, phoneNumber, lastName, firstName);
        return call("POST auth/oauth/google/phone", false, true, () -> api.linkGooglePhone(body));
    }

    /** {@code POST /auth/oauth/google/phone/resume} — lay lai QR. */
    @NonNull
    public ApiCall<GooglePhoneLinkResult> resumeGooglePhoneLink(@NonNull String linkToken) {
        GooglePhoneLinkBody body = GooglePhoneLinkBody.resume(linkToken);
        return call(
                "POST auth/oauth/google/phone/resume",
                false,
                true,
                () -> api.resumeGooglePhoneLink(body)
        );
    }

    /** {@code POST /auth/oauth/google/phone/confirm} — xac nhan ma, nhan phien. */
    @NonNull
    public ApiCall<GoogleRegisterResult> confirmGooglePhoneLink(
            @NonNull String linkToken,
            @NonNull String code
    ) {
        GooglePhoneConfirmBody body = new GooglePhoneConfirmBody(linkToken, code);
        return call(
                "POST auth/oauth/google/phone/confirm",
                false,
                true,
                () -> api.confirmGooglePhoneLink(body)
        );
    }

    // =============================================================== tai khoan

    /** {@code PUT /users/me} — cap nhat ho so nguoi dung. */
    @NonNull
    public ApiCall<User> updateProfile(@NonNull UpdateProfileBody body) {
        return call("PUT users/me", true, true, () -> api.updateProfile(body));
    }

    /** Helper tien ich cap nhat ho so. */
    @NonNull
    public ApiCall<User> updateProfile(
            @Nullable String firstName,
            @Nullable String lastName,
            @Nullable String avatarUrl
    ) {
        return updateProfile(new UpdateProfileBody(firstName, lastName, avatarUrl));
    }

    /** {@code DELETE /users/me} — xoa vinh vien tai khoan. */
    @NonNull
    public ApiCall<Void> deleteAccount(@Nullable String password) {
        DeleteAccountBody body = new DeleteAccountBody(password);
        return call("DELETE users/me", true, false, () -> api.deleteAccount(body));
    }

    /** {@code GET /health} — kiem tra API con song. */
    @NonNull
    public ApiCall<Map<String, Object>> health() {
        return call("GET health", false, true, api::health);
    }

    // ================================================================== study
    //
    // Tat ca di qua proxy cua auth service, cung Bearer token voi auth.
    // Study service tu xac thuc token bang cach goi nguoc lai /auth/me.

    /**
     * {@code POST /study-sessions/start} — bat dau phien.
     *
     * <p>Idempotent: da co phien dang hoat dong thi server tra lai chinh phien
     * do, khong tao phien moi. Double-tap an toan.
     */
    @NonNull
    public ApiCall<StudySession> startStudySession(@NonNull StudyActivityType type) {
        StartStudySessionBody body = new StartStudySessionBody(type);
        return call("POST study-sessions/start", true, true, () -> api.startStudySession(body));
    }

    /** {@code POST /study-sessions/{id}/end} — ket thuc phien, chot so giay. */
    @NonNull
    public ApiCall<StudySession> endStudySession(long sessionId) {
        return call(
                "POST study-sessions/" + sessionId + "/end",
                true,
                true,
                () -> api.endStudySession(sessionId)
        );
    }

    /**
     * {@code POST /study-sessions/{id}/heartbeat} — bao "toi van dang hoc".
     *
     * <p>Goi moi 45 giay khi app con mo. Khong co heartbeat thi server khong
     * phan biet duoc app bi kill voi nguoi dung dang hoc va se chot thoi gian
     * sai (hoac phong to len hang gio).
     */
    @NonNull
    public ApiCall<StudySession> heartbeat(long sessionId) {
        return call(
                "POST study-sessions/" + sessionId + "/heartbeat",
                true,
                true,
                () -> api.heartbeat(sessionId)
        );
    }

    /**
     * {@code POST /study-sessions/active/heartbeat} — heartbeat cho phien dang
     * hoat dong khi app khong nho id.
     *
     * <p>Tra {@code null} khi khong co phien (204) — do la trang thai binh
     * thuong, khong phai loi.
     */
    @NonNull
    public ApiCall<StudySession> heartbeatActive() {
        return call("POST study-sessions/active/heartbeat", true, false, api::heartbeatActive);
    }

    /**
     * {@code GET /study-sessions/active} — phien dang hoat dong, {@code null}
     * khi khong co (204).
     *
     * <p>Neu phien da treo qua han heartbeat, server tu dong dong phien va tra
     * ve {@code COMPLETED} voi {@code closedReason = STALE} — van la du lieu,
     * khong phai null.
     */
    @NonNull
    public ApiCall<StudySession> activeStudySession() {
        return call("GET study-sessions/active", true, false, api::activeStudySession);
    }

    /**
     * {@code POST /study-sessions/{id}/face-down} — up dien thoai xuong, bat
     * dau tinh gio.
     *
     * <p>{@code WAITING}/{@code PAUSED} chuyen sang {@code STUDYING} va mo
     * segment moi. Dang {@code STUDYING} thi tra lai trang thai (idempotent).
     */
    @NonNull
    public ApiCall<StudySession> faceDown(long sessionId) {
        return call(
                "POST study-sessions/" + sessionId + "/face-down",
                true,
                true,
                () -> api.faceDown(sessionId)
        );
    }

    /**
     * {@code POST /study-sessions/{id}/pick-up} — nhac dien thoai len, tam dung.
     *
     * <p>{@code STUDYING} dong segment va cong don thoi gian. Dang
     * {@code PAUSED} tra lai trang thai (idempotent).
     */
    @NonNull
    public ApiCall<StudySession> pickUp(long sessionId) {
        return call(
                "POST study-sessions/" + sessionId + "/pick-up",
                true,
                true,
                () -> api.pickUp(sessionId)
        );
    }

    /**
     * {@code GET /study-sessions/active/outside-study} — phien
     * {@code OUTSIDE_STUDY} dang hoat dong, {@code null} khi khong co (204).
     */
    @NonNull
    public ApiCall<StudySession> activeOutsideStudy() {
        return call(
                "GET study-sessions/active/outside-study",
                true,
                false,
                api::activeOutsideStudy
        );
    }

    // ================================================================= helper

    @NonNull
    private static <T> ApiCall<T> call(
            @NonNull String description,
            boolean requiresAuth,
            boolean expectsData,
            @NonNull ApiCall.Factory<T> factory
    ) {
        return new ApiCall<>(factory, description, requiresAuth, expectsData);
    }
}
