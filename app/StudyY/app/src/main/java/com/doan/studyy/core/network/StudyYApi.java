package com.doan.studyy.core.network;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.network.body.ChangePasswordBody;
import com.doan.studyy.core.network.body.ChangePhoneBody;
import com.doan.studyy.core.network.body.DeleteAccountBody;
import com.doan.studyy.core.network.body.LinkGoogleBody;
import com.doan.studyy.core.network.body.ForgotPasswordBody;
import com.doan.studyy.core.network.body.GoogleLoginBody;
import com.doan.studyy.core.network.body.GooglePhoneConfirmBody;
import com.doan.studyy.core.network.body.GooglePhoneLinkBody;
import com.doan.studyy.core.network.body.LoginBody;
import com.doan.studyy.core.network.body.PasskeyFinishBody;
import com.doan.studyy.data.model.PasskeyInfo;
import com.doan.studyy.data.model.PasskeyOptions;
import com.doan.studyy.core.network.body.RefreshTokenBody;
import com.doan.studyy.core.network.body.RegisterBody;
import com.doan.studyy.core.network.body.ResetPasswordBody;
import com.doan.studyy.core.network.body.StartStudySessionBody;
import com.doan.studyy.core.network.body.DeviceSyncBody;
import com.doan.studyy.core.network.body.FlashcardFolderBody;
import com.doan.studyy.core.network.body.FlashcardInputBody;
import com.doan.studyy.core.network.body.FlashcardResultBody;
import com.doan.studyy.core.network.body.FlashcardSetBody;
import com.doan.studyy.core.network.body.FlashcardSetUpdateBody;
import com.doan.studyy.data.model.FlashcardFolderRemote;
import com.doan.studyy.data.model.FlashcardPage;
import com.doan.studyy.data.model.FlashcardRemote;
import com.doan.studyy.data.model.FlashcardResultRemote;
import com.doan.studyy.data.model.FlashcardSetRemote;
import com.doan.studyy.data.model.FlashcardStats;
import okhttp3.RequestBody;
import com.doan.studyy.core.network.body.ScheduleEventBody;
import com.doan.studyy.core.network.body.StudyGoalBody;
import com.doan.studyy.data.model.DeviceSyncResult;
import com.doan.studyy.data.model.ScheduleEventRemote;
import com.doan.studyy.core.network.body.UpdateStudyGoalBody;
import com.doan.studyy.core.network.body.TotpConfirmBody;
import com.doan.studyy.core.network.body.TotpSetupBody;
import com.doan.studyy.core.network.body.UpdateProfileBody;
import com.doan.studyy.data.model.AuthSession;
import com.doan.studyy.data.model.GoogleLoginResult;
import com.doan.studyy.data.model.GooglePhoneLinkResult;
import com.doan.studyy.data.model.GoogleRegisterResult;
import com.doan.studyy.data.model.RegisterResult;
import com.doan.studyy.data.model.StudyActivityType;
import com.doan.studyy.data.model.StudyGoal;
import com.doan.studyy.data.model.StudyGoalWeekDay;
import com.doan.studyy.data.model.StudySession;
import com.doan.studyy.data.model.StudyStatistics;
import com.doan.studyy.data.model.TotpConfirmResult;
import com.doan.studyy.data.model.TotpSetup;
import com.doan.studyy.data.model.User;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.HTTP;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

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

    // ================================================================== passkey

    /** {@code POST /auth/passkeys/login/options} - xin challenge dang nhap (cong khai). */
    @NonNull
    @POST("auth/passkeys/login/options")
    Call<ApiResponse<PasskeyOptions>> passkeyLoginOptions();

    /** {@code POST /auth/passkeys/login/finish} - doi ket qua Credential Manager lay phien. */
    @NonNull
    @POST("auth/passkeys/login/finish")
    Call<ApiResponse<AuthSession>> passkeyLoginFinish(@NonNull @Body PasskeyFinishBody body);

    /** {@code POST /auth/passkeys/register/options} - xin challenge tao ma khoa (can token). */
    @NonNull
    @POST("auth/passkeys/register/options")
    Call<ApiResponse<PasskeyOptions>> passkeyRegisterOptions();

    /** {@code POST /auth/passkeys/register/finish} - luu ma khoa vua tao (can token). */
    @NonNull
    @POST("auth/passkeys/register/finish")
    Call<ApiResponse<PasskeyInfo>> passkeyRegisterFinish(@NonNull @Body PasskeyFinishBody body);

    // =============================================================== tai khoan

    /**
     * {@code PUT /users/me} — sua ho va ten cua chinh minh.
     *
     * <p>Tra ve cung hinh dang voi {@code GET /auth/me} de man hinh Profile cap
     * nhat ngay ma khong phai goi them mot request.
     */
    @NonNull
    @PUT("users/me")
    Call<ApiResponse<User>> updateProfile(@NonNull @Body UpdateProfileBody body);

    /** {@code PUT /users/me/phone} — doi so dien thoai, can ma TOTP. */
    @NonNull
    @PUT("users/me/phone")
    Call<ApiResponse<User>> changePhone(@NonNull @Body ChangePhoneBody body);

    /** {@code POST /users/me/google} — lien ket Google, chi lam duoc mot lan. */
    @NonNull
    @POST("users/me/google")
    Call<ApiResponse<User>> linkGoogle(@NonNull @Body LinkGoogleBody body);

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

    /**
     * {@code GET /study-sessions/statistics} — thoi gian hoc that cua nguoi
     * dang dang nhap.
     *
     * <p>Tra ca ngay lan thang trong mot response: man Trang chu va man Tong
     * thoi gian hoc can hai con so khac nhau nhung cung mot nguon, nen gop lai
     * de chi mot vong goi mang va khong bao gio lech nhau.
     */
    @NonNull
    @GET("study-sessions/statistics")
    Call<ApiResponse<StudyStatistics>> studyStatistics(
            @NonNull @Query("month") String month,
            @NonNull @Query("tz") String timeZone
    );

    // ============================================================== muc tieu

    /** {@code GET /study-goals?date=&tz=} - muc tieu hieu luc cua mot ngay kem tien do. */
    @NonNull
    @GET("study-goals")
    Call<ApiResponse<List<StudyGoal>>> studyGoals(
            @NonNull @Query("date") String date,
            @NonNull @Query("tz") String timeZone
    );

    /** {@code GET /study-goals/week?start=&tz=} - tom tat 7 ngay de to mau o thu. */
    @NonNull
    @GET("study-goals/week")
    Call<ApiResponse<List<StudyGoalWeekDay>>> studyGoalWeek(
            @NonNull @Query("start") String start,
            @NonNull @Query("tz") String timeZone
    );

    /** {@code POST /study-goals} - tao muc tieu (201). */
    @NonNull
    @POST("study-goals")
    Call<ApiResponse<StudyGoal>> createStudyGoal(
            @NonNull @Query("tz") String timeZone,
            @NonNull @Body StudyGoalBody body
    );

    /** {@code PUT /study-goals/{id}} - sua chi so cua muc tieu. */
    @NonNull
    @PUT("study-goals/{id}")
    Call<ApiResponse<StudyGoal>> updateStudyGoal(
            @Path("id") long id,
            @NonNull @Query("tz") String timeZone,
            @NonNull @Body UpdateStudyGoalBody body
    );

    /** {@code DELETE /study-goals/{id}} - xoa muc tieu; server tra 204 khong body. */
    @NonNull
    @DELETE("study-goals/{id}")
    Call<ApiResponse<Void>> deleteStudyGoal(@Path("id") long id);

    // ================================================================== lich

    /** {@code GET /schedule-events?from=&to=} - su kien goc co the roi vao khoang (toi da 92 ngay). */
    @NonNull
    @GET("schedule-events")
    Call<ApiResponse<List<ScheduleEventRemote>>> scheduleEvents(
            @NonNull @Query("from") String from,
            @NonNull @Query("to") String to
    );

    /** {@code PUT /schedule-events/{id}} - tao hoac sua theo id do client sinh. */
    @NonNull
    @PUT("schedule-events/{id}")
    Call<ApiResponse<ScheduleEventRemote>> upsertScheduleEvent(
            @NonNull @Path("id") String id,
            @NonNull @Body ScheduleEventBody body
    );

    /** {@code DELETE /schedule-events/{id}} - xoa mem; server tra 204 khong body. */
    @NonNull
    @DELETE("schedule-events/{id}")
    Call<ApiResponse<Void>> deleteScheduleEvent(@NonNull @Path("id") String id);

    /** {@code POST /schedule-events/sync} - day su kien tu lich thiet bi len server. */
    @NonNull
    @POST("schedule-events/sync")
    Call<ApiResponse<DeviceSyncResult>> syncScheduleEvents(@NonNull @Body DeviceSyncBody body);

    // =============================================================== flashcard

    /** {@code GET /flashcards/sets} - thu vien co tim kiem, loc, sap xep, phan trang. */
    @NonNull
    @GET("flashcards/sets")
    Call<ApiResponse<FlashcardPage>> flashcardSets(
            @Nullable @Query("q") String query,
            @Nullable @Query("scope") String scope,
            @Nullable @Query("sort") String sort,
            @Query("page") int page,
            @Query("size") int size
    );

    /** {@code POST /flashcards/sets} - tao bo kem danh sach the (201). */
    @NonNull
    @POST("flashcards/sets")
    Call<ApiResponse<FlashcardSetRemote>> createFlashcardSet(@NonNull @Body FlashcardSetBody body);

    /** {@code POST /flashcards/sets/import} - noi dung tep gui tho trong body (khong multipart). */
    @NonNull
    @POST("flashcards/sets/import")
    Call<ApiResponse<FlashcardSetRemote>> importFlashcardSet(
            @NonNull @Query("filename") String filename,
            @Nullable @Query("name") String name,
            @NonNull @Body RequestBody content
    );

    /** {@code GET /flashcards/sets/{id}} - bo kem day du the. */
    @NonNull
    @GET("flashcards/sets/{id}")
    Call<ApiResponse<FlashcardSetRemote>> flashcardSet(@Path("id") long id);

    /** {@code PUT /flashcards/sets/{id}} - sua thong tin bo (chi chu so huu). */
    @NonNull
    @PUT("flashcards/sets/{id}")
    Call<ApiResponse<FlashcardSetRemote>> updateFlashcardSet(
            @Path("id") long id,
            @NonNull @Body FlashcardSetUpdateBody body
    );

    /** {@code DELETE /flashcards/sets/{id}} - server tra 204 khong body. */
    @NonNull
    @DELETE("flashcards/sets/{id}")
    Call<ApiResponse<Void>> deleteFlashcardSet(@Path("id") long id);

    /** {@code POST /flashcards/sets/{id}/cards} - them mot the (201). */
    @NonNull
    @POST("flashcards/sets/{id}/cards")
    Call<ApiResponse<FlashcardRemote>> addFlashcard(
            @Path("id") long setId,
            @NonNull @Body FlashcardInputBody body
    );

    /** {@code PUT /flashcards/cards/{id}} - sua noi dung the. */
    @NonNull
    @PUT("flashcards/cards/{id}")
    Call<ApiResponse<FlashcardRemote>> updateFlashcard(
            @Path("id") long id,
            @NonNull @Body FlashcardInputBody body
    );

    /** {@code DELETE /flashcards/cards/{id}} - server tra 204 khong body. */
    @NonNull
    @DELETE("flashcards/cards/{id}")
    Call<ApiResponse<Void>> deleteFlashcard(@Path("id") long id);

    /** {@code PUT /flashcards/cards/{id}/images/{side}} - anh JPEG/PNG/WebP toi da 1 MB, server tra 204. */
    @NonNull
    @PUT("flashcards/cards/{id}/images/{side}")
    Call<ApiResponse<Void>> putFlashcardImage(
            @Path("id") long id,
            @NonNull @Path("side") String side,
            @NonNull @Body RequestBody content
    );

    /** {@code DELETE /flashcards/cards/{id}/images/{side}} - server tra 204. */
    @NonNull
    @DELETE("flashcards/cards/{id}/images/{side}")
    Call<ApiResponse<Void>> deleteFlashcardImage(
            @Path("id") long id,
            @NonNull @Path("side") String side
    );

    /** {@code GET /flashcards/cards/{id}/images/{side}} - byte anh tho, khong boc envelope. */
    @NonNull
    @GET("flashcards/cards/{id}/images/{side}")
    Call<okhttp3.ResponseBody> flashcardImage(
            @Path("id") long id,
            @NonNull @Path("side") String side
    );

    /** {@code POST /flashcards/sets/{id}/results} - ghi ket qua mot luot hoc (201). */
    @NonNull
    @POST("flashcards/sets/{id}/results")
    Call<ApiResponse<FlashcardResultRemote>> recordFlashcardResult(
            @Path("id") long setId,
            @NonNull @Body FlashcardResultBody body
    );

    /** {@code GET /flashcards/sets/{id}/stats} - thong ke cua nguoi goi tren bo. */
    @NonNull
    @GET("flashcards/sets/{id}/stats")
    Call<ApiResponse<FlashcardStats>> flashcardStats(@Path("id") long setId);

    /** {@code GET /flashcards/folders}. */
    @NonNull
    @GET("flashcards/folders")
    Call<ApiResponse<List<FlashcardFolderRemote>>> flashcardFolders();

    /** {@code POST /flashcards/folders} (201). */
    @NonNull
    @POST("flashcards/folders")
    Call<ApiResponse<FlashcardFolderRemote>> createFlashcardFolder(
            @NonNull @Body FlashcardFolderBody body
    );

    /** {@code PUT /flashcards/folders/{id}} - doi ten. */
    @NonNull
    @PUT("flashcards/folders/{id}")
    Call<ApiResponse<FlashcardFolderRemote>> renameFlashcardFolder(
            @Path("id") long id,
            @NonNull @Body FlashcardFolderBody body
    );

    /** {@code DELETE /flashcards/folders/{id}} - cac bo ben trong duoc giu lai. */
    @NonNull
    @DELETE("flashcards/folders/{id}")
    Call<ApiResponse<Void>> deleteFlashcardFolder(@Path("id") long id);

    // ================================================================== luyen de
    //
    // Test service (:8083) di qua proxy cua auth. Du lieu tra ve cung boc
    // {success, message, data}; Page nam trong data.

    /** {@code GET /public/tests?q=&page=&size=} - tim de da xuat ban (khong can token). */
    @NonNull
    @GET("public/tests")
    Call<ApiResponse<com.doan.studyy.data.model.TestPage<com.doan.studyy.data.model.TestSummaryRemote>>> publicTests(
            @Nullable @Query("q") String query,
            @Query("page") int page,
            @Query("size") int size
    );

    /** {@code GET /public/tests/{id}} - de kem cau hoi, khong lo dap an dung. */
    @NonNull
    @GET("public/tests/{id}")
    Call<ApiResponse<com.doan.studyy.data.model.TestDetailRemote>> publicTest(@Path("id") long id);

    /** {@code GET /tests/mine?status=&page=&size=} - de do minh tao (ca ban nhap). */
    @NonNull
    @GET("tests/mine")
    Call<ApiResponse<com.doan.studyy.data.model.TestPage<com.doan.studyy.data.model.TestSummaryRemote>>> myTests(
            @Nullable @Query("status") String status,
            @Query("page") int page,
            @Query("size") int size
    );

    /** {@code POST /tests} - tao de (ban nhap). */
    @NonNull
    @POST("tests")
    Call<ApiResponse<com.doan.studyy.data.model.TestSummaryRemote>> createTest(
            @NonNull @Body com.doan.studyy.core.network.body.CreateTestBody body
    );

    /** {@code POST /tests/{id}/questions/bulk} - tao nhieu cau mot lan, tat ca hoac khong. */
    @NonNull
    @POST("tests/{id}/questions/bulk")
    Call<ApiResponse<com.google.gson.JsonElement>> addQuestionsBulk(
            @Path("id") long id,
            @NonNull @Body com.doan.studyy.core.network.body.BulkQuestionsBody body
    );

    /** {@code POST /tests/{id}/publish} - xuat ban de (de tro thanh cong khai). */
    @NonNull
    @POST("tests/{id}/publish")
    Call<ApiResponse<com.doan.studyy.data.model.TestSummaryRemote>> publishTest(@Path("id") long id);

    /** {@code POST /tests/{id}/attempts} - bat dau (hoac tiep tuc) mot luot lam bai (201). */
    @NonNull
    @POST("tests/{id}/attempts")
    Call<ApiResponse<com.doan.studyy.data.model.TestAttemptRemote>> startTestAttempt(@Path("id") long id);

    /** {@code PUT /attempts/{id}/answer} - luu hoac doi dap an mot cau. */
    @NonNull
    @PUT("attempts/{id}/answer")
    Call<ApiResponse<com.google.gson.JsonElement>> saveTestAnswer(
            @Path("id") long id,
            @NonNull @Body com.doan.studyy.core.network.body.SaveAnswerBody body
    );

    /** {@code POST /attempts/{id}/submit} - nop bai, tra so cau dung/sai. */
    @NonNull
    @POST("attempts/{id}/submit")
    Call<ApiResponse<com.doan.studyy.data.model.TestAttemptRemote>> submitTestAttempt(@Path("id") long id);

    /** {@code GET /attempts/mine?page=&size=} - cac luot da nop. */
    @NonNull
    @GET("attempts/mine")
    Call<ApiResponse<com.doan.studyy.data.model.TestPage<com.doan.studyy.data.model.TestAttemptMineRemote>>> myTestAttempts(
            @Query("page") int page,
            @Query("size") int size
    );

    /** {@code GET /attempts/{id}/review?filter=all|correct|wrong}. */
    @NonNull
    @GET("attempts/{id}/review")
    Call<ApiResponse<com.doan.studyy.data.model.TestReviewRemote>> reviewTestAttempt(
            @Path("id") long id,
            @NonNull @Query("filter") String filter
    );
}
