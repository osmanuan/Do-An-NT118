package com.doan.studyy.core.network;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.network.body.BulkQuestionsBody;
import com.doan.studyy.core.network.body.ChangePasswordBody;
import com.doan.studyy.core.network.body.ChangePhoneBody;
import com.doan.studyy.core.network.body.CreateTestBody;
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
import com.doan.studyy.core.network.body.SaveAnswerBody;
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
import com.doan.studyy.core.network.body.UpdateTestBody;
import com.doan.studyy.data.model.AuthSession;
import com.doan.studyy.data.model.GoogleLoginResult;
import com.doan.studyy.data.model.GooglePhoneLinkResult;
import com.doan.studyy.data.model.GoogleRegisterResult;
import com.doan.studyy.data.model.OwnerQuestionRemote;
import com.doan.studyy.data.model.RegisterResult;
import com.doan.studyy.data.model.StudyActivityType;
import com.doan.studyy.data.model.StudyGoal;
import com.doan.studyy.data.model.StudyGoalWeekDay;
import com.doan.studyy.data.model.StudySession;
import com.doan.studyy.data.model.StudyStatistics;
import com.doan.studyy.data.model.TestAttemptMineRemote;
import com.doan.studyy.data.model.TestAttemptRemote;
import com.doan.studyy.data.model.TestDetailRemote;
import com.doan.studyy.data.model.TestPage;
import com.doan.studyy.data.model.TestReviewRemote;
import com.doan.studyy.data.model.TestSummaryRemote;
import com.doan.studyy.data.model.TotpConfirmResult;
import com.doan.studyy.data.model.TotpSetup;
import com.doan.studyy.data.model.User;
import com.google.gson.JsonElement;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.HTTP;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

/**
 * Hợp đồng HTTP của backend StudyY, viết dưới dạng Retrofit interface.
 *
 * Mỗi phương thức trả về Call của envelope ApiResponse.
 * ApiClient chạy call, bóc envelope, chuẩn hóa lỗi và trả về model.
 *
 * Đường dẫn ở đây là tương đối so với Constants.API_BASE_URL
 * (mặc định https://studxy-api.finnvnoi.top/api/v1/). Không bắt đầu
 * bằng '/' vì Retrofit sẽ coi là đường dẫn tuyệt đối và cắt mất /api/v1.
 *
 * Endpoint study đi qua auth service (proxy) nên app chỉ cần một base URL
 * và dùng chung access token. Study service thật vẫn chỉ nghe loopback 127.0.0.1:8082.
 */
public interface StudyYApi {

    // ================================================================ đăng ký

    /** POST /auth/register — Tạo tài khoản, nhận secret TOTP để vẽ QR. */
    @POST("auth/register")
    Call<ApiResponse<RegisterResult>> register(
            @NonNull @Body RegisterBody body
    );

    /** POST /auth/totp/setup — Cấp lại secret TOTP khi chưa kích hoạt. */
    @POST("auth/totp/setup")
    Call<ApiResponse<TotpSetup>> setupTotp(
            @NonNull @Body TotpSetupBody body
    );

    /** POST /auth/totp/confirm — Kích hoạt tài khoản bằng mã 6 số. */
    @POST("auth/totp/confirm")
    Call<ApiResponse<TotpConfirmResult>> confirmTotp(
            @NonNull @Body TotpConfirmBody body
    );

    // ============================================================== đăng nhập

    /**
     * POST /auth/login — Số điện thoại hoặc email + mật khẩu.
     *
     * Dùng LoginBody.byPhone hoặc LoginBody.byEmail; chỉ trường tương ứng được gửi trong JSON.
     */
    @POST("auth/login")
    Call<ApiResponse<AuthSession>> login(
            @NonNull @Body LoginBody body
    );

    /** POST /auth/refresh — Đổi refresh token lấy cặp mới. */
    @POST("auth/refresh")
    Call<ApiResponse<AuthSession>> refresh(
            @NonNull @Body RefreshTokenBody body
    );

    /**
     * POST /auth/logout — Thu hồi refresh token.
     *
     * Endpoint này nằm trong permitAll và xác định phiên bằng chính
     * refreshToken trong body, nên ApiClient không gắn Bearer:
     * đăng xuất vẫn chạy được khi access token đã hết hạn.
     */
    @POST("auth/logout")
    Call<ApiResponse<Void>> logout(
            @NonNull @Body RefreshTokenBody body
    );

    /** GET /auth/me — Hồ sơ người dùng đang đăng nhập. */
    @GET("auth/me")
    Call<ApiResponse<User>> me();

    // ================================================================ mật khẩu

    /** POST /auth/password/forgot — Luôn 200, không lộ tài khoản. */
    @POST("auth/password/forgot")
    Call<ApiResponse<Void>> forgotPassword(
            @NonNull @Body ForgotPasswordBody body
    );

    /** POST /auth/password/reset — Đặt lại bằng mã TOTP / mã khôi phục. */
    @POST("auth/password/reset")
    Call<ApiResponse<Void>> resetPassword(
            @NonNull @Body ResetPasswordBody body
    );

    /** POST /auth/password/change — Đổi (hoặc đặt lần đầu) mật khẩu. */
    @POST("auth/password/change")
    Call<ApiResponse<Void>> changePassword(
            @NonNull @Body ChangePasswordBody body
    );

    // ================================================================== google

    /** POST /auth/oauth/google — Đổi Google ID token thành phiên StudyY. */
    @POST("auth/oauth/google")
    Call<ApiResponse<GoogleLoginResult>> loginWithGoogle(
            @NonNull @Body GoogleLoginBody body
    );

    /** POST /auth/oauth/google/phone — Gắn số điện thoại, nhận QR. */
    @POST("auth/oauth/google/phone")
    Call<ApiResponse<GooglePhoneLinkResult>> linkGooglePhone(
            @NonNull @Body GooglePhoneLinkBody body
    );

    /** POST /auth/oauth/google/phone/resume — Lấy lại QR. */
    @POST("auth/oauth/google/phone/resume")
    Call<ApiResponse<GooglePhoneLinkResult>> resumeGooglePhoneLink(
            @NonNull @Body GooglePhoneLinkBody body
    );

    /** POST /auth/oauth/google/phone/confirm — Xác nhận mã, nhận phiên. */
    @POST("auth/oauth/google/phone/confirm")
    Call<ApiResponse<GoogleRegisterResult>> confirmGooglePhoneLink(
            @NonNull @Body GooglePhoneConfirmBody body
    );

    // ================================================================== passkey

    /** POST /auth/passkeys/login/options — Xin challenge đăng nhập (công khai). */
    @POST("auth/passkeys/login/options")
    Call<ApiResponse<PasskeyOptions>> passkeyLoginOptions();

    /** POST /auth/passkeys/login/finish — Đổi kết quả Credential Manager lấy phiên. */
    @POST("auth/passkeys/login/finish")
    Call<ApiResponse<AuthSession>> passkeyLoginFinish(
            @NonNull @Body PasskeyFinishBody body
    );

    /** POST /auth/passkeys/register/options — Xin challenge tạo mã khóa (cần token). */
    @POST("auth/passkeys/register/options")
    Call<ApiResponse<PasskeyOptions>> passkeyRegisterOptions();

    /** POST /auth/passkeys/register/finish — Lưu mã khóa vừa tạo (cần token). */
    @POST("auth/passkeys/register/finish")
    Call<ApiResponse<PasskeyInfo>> passkeyRegisterFinish(
            @NonNull @Body PasskeyFinishBody body
    );

    // =============================================================== tài khoản

    /**
     * PUT /users/me — Sửa họ và tên của chính mình.
     *
     * Trả về cùng hình dáng với GET /auth/me để màn hình Profile cập
     * nhật ngay mà không phải gọi thêm một request.
     */
    @PUT("users/me")
    Call<ApiResponse<User>> updateProfile(
            @NonNull @Body UpdateProfileBody body
    );

    /** PUT /users/me/phone — Đổi số điện thoại, cần mã TOTP. */
    @PUT("users/me/phone")
    Call<ApiResponse<User>> changePhone(
            @NonNull @Body ChangePhoneBody body
    );

    /** POST /users/me/google — Liên kết Google, chỉ làm được một lần. */
    @POST("users/me/google")
    Call<ApiResponse<User>> linkGoogle(
            @NonNull @Body LinkGoogleBody body
    );

    /** DELETE /users/me — Xóa vĩnh viễn tài khoản. */
    @HTTP(method = "DELETE", path = "users/me", hasBody = true)
    Call<ApiResponse<Void>> deleteAccount(
            @NonNull @Body DeleteAccountBody body
    );

    /** GET /health — Kiểm tra API còn sống. */
    @GET("health")
    Call<ApiResponse<Map<String, Object>>> health();

    // ================================================================== study

    /**
     * POST /study-sessions/start — Bắt đầu phiên.
     *
     * Idempotent: nếu đã có phiên đang hoạt động, server trả lại chính
     * phiên đó (200), không tạo phiên mới và không trả 409. Double-tap an toàn.
     */
    @POST("study-sessions/start")
    Call<ApiResponse<StudySession>> startStudySession(
            @NonNull @Body StartStudySessionBody body
    );

    /**
     * POST /study-sessions/{id}/end — Kết thúc phiên, chốt số giây.
     *
     * Idempotent: gọi lần hai trả lại trạng thái đã kết thúc, không đổi số.
     */
    @POST("study-sessions/{sessionId}/end")
    Call<ApiResponse<StudySession>> endStudySession(
            @Path("sessionId") long sessionId
    );

    /**
     * POST /study-sessions/{id}/heartbeat — Báo "tôi vẫn đang học".
     *
     * Gọi mỗi 30-60 giây khi app còn mở. Không có heartbeat thì server
     * không phân biệt được app bị kill với người dùng đang học, và sẽ chốt
     * thời gian sai (hoặc phóng to lên hàng giờ).
     */
    @POST("study-sessions/{sessionId}/heartbeat")
    Call<ApiResponse<StudySession>> heartbeat(
            @Path("sessionId") long sessionId
    );

    /**
     * POST /study-sessions/active/heartbeat — Heartbeat cho phiên đang
     * hoạt động mà app không nhớ id.
     *
     * 204 khi không có phiên — đó là trạng thái bình thường, không phải lỗi.
     */
    @POST("study-sessions/active/heartbeat")
    Call<ApiResponse<StudySession>> heartbeatActive();

    /**
     * GET /study-sessions/active — Phiên đang hoạt động.
     *
     * 200 + data khi có, 204 khi không. Nếu phiên đã treo quá hạn heartbeat,
     * endpoint này tự động đóng phiên và trả về COMPLETED với closedReason = STALE.
     */
    @GET("study-sessions/active")
    Call<ApiResponse<StudySession>> activeStudySession();

    /**
     * POST /study-sessions/{id}/face-down — Úp điện thoại xuống.
     *
     * WAITING hoặc PAUSED chuyển sang STUDYING và mở segment mới.
     * Đang STUDYING thì trả lại trạng thái (idempotent).
     * Trạng thái khác (đã kết thúc) trả 409.
     */
    @POST("study-sessions/{sessionId}/face-down")
    Call<ApiResponse<StudySession>> faceDown(
            @Path("sessionId") long sessionId
    );

    /**
     * POST /study-sessions/{id}/pick-up — Nhấc điện thoại lên.
     *
     * STUDYING đóng segment và cộng dồn thời gian. Đang
     * PAUSED trả lại trạng thái (idempotent).
     */
    @POST("study-sessions/{sessionId}/pick-up")
    Call<ApiResponse<StudySession>> pickUp(
            @Path("sessionId") long sessionId
    );

    /**
     * GET /study-sessions/active/outside-study — Phiên
     * OUTSIDE_STUDY đang hoạt động; 204 nếu không có.
     */
    @GET("study-sessions/active/outside-study")
    Call<ApiResponse<StudySession>> activeOutsideStudy();

    /**
     * GET /study-sessions/statistics — Thời gian học thật của người đang đăng nhập.
     *
     * Trả cả ngày lẫn tháng trong một response: màn Trang chủ và màn Tổng
     * thời gian học cần hai con số khác nhau nhưng cùng một nguồn, nên gộp lại
     * để chỉ một vòng gọi mạng và không bao giờ lệch nhau.
     */
    @GET("study-sessions/statistics")
    Call<ApiResponse<StudyStatistics>> studyStatistics(
            @NonNull @Query("month") String month,
            @NonNull @Query("tz") String timeZone
    );

    // ============================================================== mục tiêu

    /** GET /study-goals?date=&tz= — Mục tiêu hiệu lực của một ngày kèm tiến độ. */
    @GET("study-goals")
    Call<ApiResponse<List<StudyGoal>>> studyGoals(
            @NonNull @Query("date") String date,
            @NonNull @Query("tz") String timeZone
    );

    /** GET /study-goals/week?start=&tz= — Tóm tắt 7 ngày để tô màu ô thứ. */
    @GET("study-goals/week")
    Call<ApiResponse<List<StudyGoalWeekDay>>> studyGoalWeek(
            @NonNull @Query("start") String start,
            @NonNull @Query("tz") String timeZone
    );

    /** POST /study-goals — Tạo mục tiêu (201). */
    @POST("study-goals")
    Call<ApiResponse<StudyGoal>> createStudyGoal(
            @NonNull @Query("tz") String timeZone,
            @NonNull @Body StudyGoalBody body
    );

    /** PUT /study-goals/{id} — Sửa chỉ số của mục tiêu. */
    @PUT("study-goals/{id}")
    Call<ApiResponse<StudyGoal>> updateStudyGoal(
            @Path("id") long id,
            @NonNull @Query("tz") String timeZone,
            @NonNull @Body UpdateStudyGoalBody body
    );

    /** DELETE /study-goals/{id} — Xóa mục tiêu; server trả 204 không body. */
    @DELETE("study-goals/{id}")
    Call<ApiResponse<Void>> deleteStudyGoal(
            @Path("id") long id
    );

    // ================================================================== lịch

    /** GET /schedule-events?from=&to= — Sự kiện gốc có thể rơi vào khoảng (tối đa 92 ngày). */
    @GET("schedule-events")
    Call<ApiResponse<List<ScheduleEventRemote>>> scheduleEvents(
            @NonNull @Query("from") String from,
            @NonNull @Query("to") String to
    );

    /** PUT /schedule-events/{id} — Tạo hoặc sửa theo id do client sinh. */
    @PUT("schedule-events/{id}")
    Call<ApiResponse<ScheduleEventRemote>> upsertScheduleEvent(
            @NonNull @Path("id") String id,
            @NonNull @Body ScheduleEventBody body
    );

    /** DELETE /schedule-events/{id} — Xóa mềm; server trả 204 không body. */
    @DELETE("schedule-events/{id}")
    Call<ApiResponse<Void>> deleteScheduleEvent(
            @NonNull @Path("id") String id
    );

    /** POST /schedule-events/sync — Đẩy sự kiện từ lịch thiết bị lên server. */
    @POST("schedule-events/sync")
    Call<ApiResponse<DeviceSyncResult>> syncScheduleEvents(
            @NonNull @Body DeviceSyncBody body
    );

    // =============================================================== flashcard

    /** GET /flashcards/sets — Thư viện có tìm kiếm, lọc, sắp xếp, phân trang. */
    @GET("flashcards/sets")
    Call<ApiResponse<FlashcardPage>> flashcardSets(
            @Nullable @Query("q") String query,
            @Nullable @Query("scope") String scope,
            @Nullable @Query("sort") String sort,
            @Query("page") int page,
            @Query("size") int size
    );

    /** POST /flashcards/sets — Tạo bộ kèm danh sách thẻ (201). */
    @POST("flashcards/sets")
    Call<ApiResponse<FlashcardSetRemote>> createFlashcardSet(
            @NonNull @Body FlashcardSetBody body
    );

    /** POST /flashcards/sets/import — Nội dung tệp gửi thô trong body (không multipart). */
    @POST("flashcards/sets/import")
    Call<ApiResponse<FlashcardSetRemote>> importFlashcardSet(
            @NonNull @Query("filename") String filename,
            @Nullable @Query("name") String name,
            @NonNull @Body RequestBody content
    );

    /** GET /flashcards/sets/{id} — Bộ kèm đầy đủ thẻ. */
    @GET("flashcards/sets/{id}")
    Call<ApiResponse<FlashcardSetRemote>> flashcardSet(
            @Path("id") long id
    );

    /** PUT /flashcards/sets/{id} — Sửa thông tin bộ (chỉ chủ sở hữu). */
    @PUT("flashcards/sets/{id}")
    Call<ApiResponse<FlashcardSetRemote>> updateFlashcardSet(
            @Path("id") long id,
            @NonNull @Body FlashcardSetUpdateBody body
    );

    /** DELETE /flashcards/sets/{id} — Server trả 204 không body. */
    @DELETE("flashcards/sets/{id}")
    Call<ApiResponse<Void>> deleteFlashcardSet(
            @Path("id") long id
    );

    /** POST /flashcards/sets/{id}/cards — Thêm một thẻ (201). */
    @POST("flashcards/sets/{id}/cards")
    Call<ApiResponse<FlashcardRemote>> addFlashcard(
            @Path("id") long setId,
            @NonNull @Body FlashcardInputBody body
    );

    /** PUT /flashcards/cards/{id} — Sửa nội dung thẻ. */
    @PUT("flashcards/cards/{id}")
    Call<ApiResponse<FlashcardRemote>> updateFlashcard(
            @Path("id") long id,
            @NonNull @Body FlashcardInputBody body
    );

    /** DELETE /flashcards/cards/{id} — Server trả 204 không body. */
    @DELETE("flashcards/cards/{id}")
    Call<ApiResponse<Void>> deleteFlashcard(
            @Path("id") long id
    );

    /** PUT /flashcards/cards/{id}/images/{side} — Ảnh JPEG/PNG/WebP tối đa 1 MB, server trả 204. */
    @PUT("flashcards/cards/{id}/images/{side}")
    Call<ApiResponse<Void>> putFlashcardImage(
            @Path("id") long id,
            @NonNull @Path("side") String side,
            @NonNull @Body RequestBody content
    );

    /** DELETE /flashcards/cards/{id}/images/{side} — Server trả 204. */
    @DELETE("flashcards/cards/{id}/images/{side}")
    Call<ApiResponse<Void>> deleteFlashcardImage(
            @Path("id") long id,
            @NonNull @Path("side") String side
    );

    /** GET /flashcards/cards/{id}/images/{side} — Byte ảnh thô, không bóc envelope. */
    @GET("flashcards/cards/{id}/images/{side}")
    Call<okhttp3.ResponseBody> flashcardImage(
            @Path("id") long id,
            @NonNull @Path("side") String side
    );

    /** POST /flashcards/sets/{id}/results — Ghi kết quả một lượt học (201). */
    @POST("flashcards/sets/{id}/results")
    Call<ApiResponse<FlashcardResultRemote>> recordFlashcardResult(
            @Path("id") long setId,
            @NonNull @Body FlashcardResultBody body
    );

    /** GET /flashcards/sets/{id}/stats — Thống kê của người gọi trên bộ. */
    @GET("flashcards/sets/{id}/stats")
    Call<ApiResponse<FlashcardStats>> flashcardStats(
            @Path("id") long setId
    );

    /** GET /flashcards/folders. */
    @GET("flashcards/folders")
    Call<ApiResponse<List<FlashcardFolderRemote>>> flashcardFolders();

    /** POST /flashcards/folders (201). */
    @POST("flashcards/folders")
    Call<ApiResponse<FlashcardFolderRemote>> createFlashcardFolder(
            @NonNull @Body FlashcardFolderBody body
    );

    /** PUT /flashcards/folders/{id} — Đổi tên. */
    @PUT("flashcards/folders/{id}")
    Call<ApiResponse<FlashcardFolderRemote>> renameFlashcardFolder(
            @Path("id") long id,
            @NonNull @Body FlashcardFolderBody body
    );

    /** DELETE /flashcards/folders/{id} — Các bộ bên trong được giữ lại. */
    @DELETE("flashcards/folders/{id}")
    Call<ApiResponse<Void>> deleteFlashcardFolder(
            @Path("id") long id
    );

    // =============================================================== test

    /** GET /public/tests — Danh sách đề thi công khai (không cần token). */
    @GET("public/tests")
    Call<ApiResponse<TestPage<TestSummaryRemote>>> publicTests(
            @Nullable @Query("q") String query,
            @Query("page") int page,
            @Query("size") int size
    );

    /** GET /public/tests/{id} — Chi tiết đề thi công khai kèm câu hỏi (không kèm đáp án đúng). */
    @GET("public/tests/{id}")
    Call<ApiResponse<TestDetailRemote>> publicTest(
            @Path("id") long id
    );

    /** GET /public/tests/code/{code} — Tìm đề thi công khai theo mã chia sẻ. */
    @GET("public/tests/code/{code}")
    Call<ApiResponse<TestDetailRemote>> publicTestByCode(
            @NonNull @Path("code") String code
    );

    /** GET /tests/mine — Danh sách đề thi của tôi (DRAFT/PUBLISHED). */
    @GET("tests/mine")
    Call<ApiResponse<TestPage<TestSummaryRemote>>> myTests(
            @Nullable @Query("status") String status,
            @Query("page") int page,
            @Query("size") int size
    );

    /** POST /tests — Tạo đề thi mới ở trạng thái DRAFT. */
    @POST("tests")
    Call<ApiResponse<TestSummaryRemote>> createTest(
            @NonNull @Body CreateTestBody body
    );

    /** GET /tests/{id} — Thông tin đề thi của chủ sở hữu. */
    @GET("tests/{id}")
    Call<ApiResponse<TestSummaryRemote>> ownedTest(
            @Path("id") long id
    );

    /** PATCH /tests/{id} — Cập nhật một phần thông tin đề thi (DRAFT). */
    @PATCH("tests/{id}")
    Call<ApiResponse<TestSummaryRemote>> updateTest(
            @Path("id") long id,
            @NonNull @Body UpdateTestBody body
    );

    /** DELETE /tests/{id} — Xóa đề thi của chủ sở hữu (204). */
    @DELETE("tests/{id}")
    Call<ApiResponse<Void>> deleteTest(
            @Path("id") long id
    );

    /** GET /tests/{id}/questions — Danh sách câu hỏi kèm đáp án đúng cho chủ sở hữu. */
    @GET("tests/{id}/questions")
    Call<ApiResponse<List<OwnerQuestionRemote>>> ownedTestQuestions(
            @Path("id") long id
    );

    /** POST /tests/{id}/questions/bulk — Thêm hàng loạt câu hỏi vào đề thi DRAFT. */
    @POST("tests/{id}/questions/bulk")
    Call<ApiResponse<List<OwnerQuestionRemote>>> addQuestionsBulk(
            @Path("id") long id,
            @NonNull @Body BulkQuestionsBody body
    );

    /** PATCH /tests/{id}/questions/{qid} — Sửa nội dung câu hỏi (chủ đề, kể cả đã xuất bản). */
    @PATCH("tests/{id}/questions/{qid}")
    Call<ApiResponse<JsonElement>> updateQuestion(
            @Path("id") long id,
            @Path("qid") long questionId,
            @NonNull @Body com.doan.studyy.core.network.body.UpdateQuestionBody body
    );

    /** DELETE /tests/{id}/questions/{qid} — Xóa câu hỏi (chỉ đề DRAFT, 204). */
    @DELETE("tests/{id}/questions/{qid}")
    Call<ApiResponse<Void>> deleteQuestion(
            @Path("id") long id,
            @Path("qid") long questionId
    );

    /** PATCH /tests/{id}/questions/{qid}/options/{oid} — Sửa nội dung / đáp án đúng. */
    @PATCH("tests/{id}/questions/{qid}/options/{oid}")
    Call<ApiResponse<JsonElement>> updateOption(
            @Path("id") long id,
            @Path("qid") long questionId,
            @Path("oid") long optionId,
            @NonNull @Body com.doan.studyy.core.network.body.UpdateOptionBody body
    );

    /** POST /tests/{id}/publish — Xuất bản đề thi DRAFT sang PUBLISHED. */
    @POST("tests/{id}/publish")
    Call<ApiResponse<TestSummaryRemote>> publishTest(
            @Path("id") long id
    );

    /** POST /tests/{id}/attempts — Bắt đầu hoặc tiếp tục lượt làm bài. */
    @POST("tests/{id}/attempts")
    Call<ApiResponse<TestAttemptRemote>> startTestAttempt(
            @Path("id") long id
    );

    /** PUT /attempts/{id}/answer — Lưu đáp án đang chọn cho một câu hỏi. */
    @PUT("attempts/{id}/answer")
    Call<ApiResponse<JsonElement>> saveTestAnswer(
            @Path("id") long id,
            @NonNull @Body SaveAnswerBody body
    );

    /** DELETE /attempts/{id}/answer — Bỏ chọn đáp án của một câu hỏi. */
    @DELETE("attempts/{id}/answer")
    Call<ApiResponse<JsonElement>> clearTestAnswer(
            @Path("id") long id,
            @Query("questionId") long questionId
    );

    /** POST /attempts/{id}/submit — Nộp bài và chấm điểm. */
    @POST("attempts/{id}/submit")
    Call<ApiResponse<TestAttemptRemote>> submitTestAttempt(
            @Path("id") long id
    );

    /** GET /attempts/{id}/result — Lấy kết quả lượt làm bài đã nộp. */
    @GET("attempts/{id}/result")
    Call<ApiResponse<TestAttemptRemote>> testAttemptResult(
            @Path("id") long id
    );

    /** GET /attempts/mine — Lịch sử các lượt làm bài đã hoàn thành của tôi. */
    @GET("attempts/mine")
    Call<ApiResponse<TestPage<TestAttemptMineRemote>>> myTestAttempts(
            @Query("page") int page,
            @Query("size") int size
    );

    /** GET /attempts/{id}/review — Xem lại chi tiết câu hỏi/đáp án của lượt làm bài. */
    @GET("attempts/{id}/review")
    Call<ApiResponse<TestReviewRemote>> reviewTestAttempt(
            @Path("id") long id,
            @NonNull @Query("filter") String filter
    );

    /** {@code POST /meetings/token} - xin quyen vao phong LiveKit. */
    @NonNull
    @POST("meetings/token")
    Call<ApiResponse<com.doan.studyy.data.model.MeetingGrant>> meetingToken(
            @NonNull @Body com.doan.studyy.core.network.body.MeetingTokenBody body
    );

    // ================================================================= nhom

    @NonNull
    @GET("groups")
    Call<ApiResponse<List<com.doan.studyy.data.model.GroupRemote>>> groups(
            @Query("mine") boolean mine,
            @Nullable @Query("q") String query
    );

    @NonNull
    @GET("groups/{id}")
    Call<ApiResponse<com.doan.studyy.data.model.GroupRemote>> group(@Path("id") long id);

    @NonNull
    @POST("groups")
    Call<ApiResponse<com.doan.studyy.data.model.GroupRemote>> createGroup(
            @NonNull @Body com.doan.studyy.core.network.body.CreateGroupBody body);

    @NonNull
    @POST("groups/{id}/join")
    Call<ApiResponse<com.doan.studyy.data.model.GroupRemote>> joinGroup(
            @Path("id") long id,
            @NonNull @Body com.doan.studyy.core.network.body.JoinGroupBody body);

    @NonNull
    @POST("groups/join-by-code")
    Call<ApiResponse<com.doan.studyy.data.model.GroupRemote>> joinGroupByCode(
            @NonNull @Body com.doan.studyy.core.network.body.JoinGroupBody body);

    @NonNull
    @POST("groups/{id}/leave")
    Call<ApiResponse<Void>> leaveGroup(@Path("id") long id);

    @NonNull
    @GET("groups/{id}/members")
    Call<ApiResponse<List<com.doan.studyy.data.model.GroupMemberRemote>>> groupMembers(
            @Path("id") long id);

    @NonNull
    @GET("groups/{id}/blocks")
    Call<ApiResponse<List<com.doan.studyy.data.model.GroupBlockRemote>>> groupBlocks(
            @Path("id") long id);

    @NonNull
    @POST("groups/{id}/blocks")
    Call<ApiResponse<Void>> blockGroupMember(
            @Path("id") long id,
            @NonNull @Body com.doan.studyy.core.network.body.GroupBlockBody body);

    @NonNull
    @DELETE("groups/{id}/blocks/{userId}")
    Call<ApiResponse<Void>> unblockGroupMember(
            @Path("id") long id, @Path("userId") long userId);

    /** {@code after}: id tin cuoi da co; null = tin moi nhat. */
    @NonNull
    @GET("groups/{id}/messages")
    Call<ApiResponse<List<com.doan.studyy.data.model.GroupMessageRemote>>> groupMessages(
            @Path("id") long id, @Nullable @Query("after") Long after);

    @NonNull
    @POST("groups/{id}/messages")
    Call<ApiResponse<com.doan.studyy.data.model.GroupMessageRemote>> sendGroupMessage(
            @Path("id") long id,
            @NonNull @Body com.doan.studyy.core.network.body.GroupMessageBody body);

    /** Gui tep: noi dung tep gui tho trong body, ten tep va chu thich o query. */
    @NonNull
    @POST("groups/{id}/messages/files")
    Call<ApiResponse<com.doan.studyy.data.model.GroupMessageRemote>> sendGroupFile(
            @Path("id") long id,
            @NonNull @Query("filename") String filename,
            @Nullable @Query("caption") String caption,
            @NonNull @Body RequestBody content);

    /** Thu hoi tin cua minh. */
    @NonNull
    @DELETE("groups/{id}/messages/{messageId}")
    Call<ApiResponse<com.doan.studyy.data.model.GroupMessageRemote>> recallGroupMessage(
            @Path("id") long id, @Path("messageId") long messageId);

    /** Byte tep dinh kem, khong boc envelope. */
    @NonNull
    @GET("groups/{id}/messages/{messageId}/file")
    Call<okhttp3.ResponseBody> groupMessageFile(
            @Path("id") long id, @Path("messageId") long messageId);
}
