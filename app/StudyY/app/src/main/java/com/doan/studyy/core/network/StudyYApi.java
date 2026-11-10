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

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.HTTP;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;

/**
 * Hop dong HTTP cua backend StudyY, viet duoi dang Retrofit interface.
 *
 * <p>Moi phuong thuc tra ve {@link Call} cua envelope {@link ApiResponse}.
 * {@link ApiClient} chay call, boc envelope, chuan hoa loi va tra ve model.
 *
 * <p>Duong dan o day la **tuong doi** so voi {@code Constants.API_BASE_URL}
 * (mac dinh {@code https://studxy-api.finnvnoi.top/api/v1/}). Khong bat dau
 * bang '/' vi Retrofit se coi la duong dan tuyet doi va cat mat {@code /api/v1}.
 *
 * <p>Endpoint study di qua auth service (proxy) nen app chi can mot base URL
 * va dung chung access token. Study service that van chi nghe loopback
 * {@code 127.0.0.1:8082}.
 */
public interface StudyYApi {

    // ================================================================ dang ky

    /** {@code POST /auth/register} — tao tai khoan, nhan secret TOTP de ve QR. */
    @NonNull
    @POST("auth/register")
    Call<ApiResponse<RegisterResult>> register(@NonNull @Body RegisterBody body);

    /** {@code POST /auth/totp/setup} — cap lai secret TOTP khi chua kich hoat. */
    @NonNull
    @POST("auth/totp/setup")
    Call<ApiResponse<TotpSetup>> setupTotp(@NonNull @Body TotpSetupBody body);

    /** {@code POST /auth/totp/confirm} — kich hoat tai khoan bang ma 6 so. */
    @NonNull
    @POST("auth/totp/confirm")
    Call<ApiResponse<TotpConfirmResult>> confirmTotp(@NonNull @Body TotpConfirmBody body);

    // ============================================================== dang nhap

    /**
     * {@code POST /auth/login} — so dien thoai **hoac** email + mat khau.
     *
     * <p>Dung {@link LoginBody#byPhone} hoac {@link LoginBody#byEmail}; chi
     * truong tuong ung duoc gui trong JSON.
     */
    @NonNull
    @POST("auth/login")
    Call<ApiResponse<AuthSession>> login(@NonNull @Body LoginBody body);

    /** {@code POST /auth/refresh} — doi refresh token lay cap moi. */
    @NonNull
    @POST("auth/refresh")
    Call<ApiResponse<AuthSession>> refresh(@NonNull @Body RefreshTokenBody body);

    /**
     * {@code POST /auth/logout} — thu hoi refresh token.
     *
     * <p>Endpoint nay nam trong {@code permitAll} va xac dinh phien bang chinh
     * {@code refreshToken} trong body, nen {@link ApiClient} khong gan Bearer:
     * dang xuat van chay duoc khi access token da het han.
     */
    @NonNull
    @POST("auth/logout")
    Call<ApiResponse<Void>> logout(@NonNull @Body RefreshTokenBody body);

    /** {@code GET /auth/me} — ho so nguoi dung dang dang nhap. */
    @NonNull
    @GET("auth/me")
    Call<ApiResponse<User>> me();

    // ================================================================ mat khau

    /** {@code POST /auth/password/forgot} — luon 200, khong lo tai khoan. */
    @NonNull
    @POST("auth/password/forgot")
    Call<ApiResponse<Void>> forgotPassword(@NonNull @Body ForgotPasswordBody body);

    /** {@code POST /auth/password/reset} — dat lai bang ma TOTP / ma khoi phuc. */
    @NonNull
    @POST("auth/password/reset")
    Call<ApiResponse<Void>> resetPassword(@NonNull @Body ResetPasswordBody body);

    /** {@code POST /auth/password/change} — doi (hoac dat lan dau) mat khau. */
    @NonNull
    @POST("auth/password/change")
    Call<ApiResponse<Void>> changePassword(@NonNull @Body ChangePasswordBody body);

    // ================================================================== google

    /** {@code POST /auth/oauth/google} — doi Google ID token thanh phien StudyY. */
    @NonNull
    @POST("auth/oauth/google")
    Call<ApiResponse<GoogleLoginResult>> loginWithGoogle(@NonNull @Body GoogleLoginBody body);

    /** {@code POST /auth/oauth/google/phone} — gan so dien thoai, nhan QR. */
    @NonNull
    @POST("auth/oauth/google/phone")
    Call<ApiResponse<GooglePhoneLinkResult>> linkGooglePhone(@NonNull @Body GooglePhoneLinkBody body);

    /** {@code POST /auth/oauth/google/phone/resume} — lay lai QR. */
    @NonNull
    @POST("auth/oauth/google/phone/resume")
    Call<ApiResponse<GooglePhoneLinkResult>> resumeGooglePhoneLink(@NonNull @Body GooglePhoneLinkBody body);

    /** {@code POST /auth/oauth/google/phone/confirm} — xac nhan ma, nhan phien. */
    @NonNull
    @POST("auth/oauth/google/phone/confirm")
    Call<ApiResponse<GoogleRegisterResult>> confirmGooglePhoneLink(@NonNull @Body GooglePhoneConfirmBody body);

    // =============================================================== tai khoan

    /** {@code PUT /users/me} — cap nhat ho so nguoi dung (ten, anh dai dien). */
    @NonNull
    @PUT("users/me")
    Call<ApiResponse<User>> updateProfile(@NonNull @Body UpdateProfileBody body);

    /** {@code DELETE /users/me} — xoa vinh vien tai khoan. */
    @NonNull
    @HTTP(method = "DELETE", path = "users/me", hasBody = true)
    Call<ApiResponse<Void>> deleteAccount(@NonNull @Body DeleteAccountBody body);

    /** {@code GET /health} — kiem tra API con song. */
    @NonNull
    @GET("health")
    Call<ApiResponse<Map<String, Object>>> health();

    // ================================================================== study
    //
    // Tat ca di qua proxy cua auth service, cung Bearer token voi auth.
    // Study service tu xac thuc token bang cach goi nguoc lai /auth/me.

    /**
     * {@code POST /study-sessions/start} — bat dau phien.
     *
     * <p>Idempotent: neu da co phien dang hoat dong, server tra lai chinh
     * phien do (200), khong tao phien moi va khong tra 409. Double-tap an toan.
     */
    @NonNull
    @POST("study-sessions/start")
    Call<ApiResponse<StudySession>> startStudySession(@NonNull @Body StartStudySessionBody body);

    /**
     * {@code POST /study-sessions/{id}/end} — ket thuc phien, chot so giay.
     *
     * <p>Idempotent: goi lan hai tra lai trang thai da ket thuc, khong doi so.
     */
    @NonNull
    @POST("study-sessions/{sessionId}/end")
    Call<ApiResponse<StudySession>> endStudySession(@Path("sessionId") long sessionId);

    /**
     * {@code POST /study-sessions/{id}/heartbeat} — bao "toi van dang hoc".
     *
     * <p>Goi moi 30-60 giay khi app con mo. Khong co heartbeat thi server
     * khong phan biet duoc app bi kill voi nguoi dung dang hoc, va se chot
     * thoi gian sai (hoac phong to len hang gio).
     */
    @NonNull
    @POST("study-sessions/{sessionId}/heartbeat")
    Call<ApiResponse<StudySession>> heartbeat(@Path("sessionId") long sessionId);

    /**
     * {@code POST /study-sessions/active/heartbeat} — heartbeat cho phien dang
     * hoat dong ma app khong nho id.
     *
     * <p>204 khi khong co phien — do la trang thai binh thuong, khong phai loi.
     */
    @NonNull
    @POST("study-sessions/active/heartbeat")
    Call<ApiResponse<StudySession>> heartbeatActive();

    /**
     * {@code GET /study-sessions/active} — phien dang hoat dong.
     *
     * <p>200 + data khi co, 204 khi khong. Neu phien da treo qua han heartbeat,
     * endpoint nay tu dong dong phien va tra ve COMPLETED voi
     * {@code closedReason = STALE}.
     */
    @NonNull
    @GET("study-sessions/active")
    Call<ApiResponse<StudySession>> activeStudySession();

    /**
     * {@code POST /study-sessions/{id}/face-down} — up dien thoai xuong.
     *
     * <p>{@code WAITING} hoac {@code PAUSED} chuyen sang {@code STUDYING} va mo
     * segment moi. Dang {@code STUDYING} thi tra lai trang thai (idempotent).
     * Trang thai khac (da ket thuc) tra 409.
     */
    @NonNull
    @POST("study-sessions/{sessionId}/face-down")
    Call<ApiResponse<StudySession>> faceDown(@Path("sessionId") long sessionId);

    /**
     * {@code POST /study-sessions/{id}/pick-up} — nhac dien thoai len.
     *
     * <p>{@code STUDYING} dong segment va cong don thoi gian. Dang
     * {@code PAUSED} tra lai trang thai (idempotent).
     */
    @NonNull
    @POST("study-sessions/{sessionId}/pick-up")
    Call<ApiResponse<StudySession>> pickUp(@Path("sessionId") long sessionId);

    /**
     * {@code GET /study-sessions/active/outside-study} — phien
     * {@code OUTSIDE_STUDY} dang hoat dong; 204 neu khong co.
     */
    @NonNull
    @GET("study-sessions/active/outside-study")
    Call<ApiResponse<StudySession>> activeOutsideStudy();
}
