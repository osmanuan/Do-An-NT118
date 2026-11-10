package com.doan.studyy.core.network;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.doan.studyy.core.network.body.LoginBody;
import com.doan.studyy.data.model.User;
import com.doan.studyy.core.network.body.RegisterBody;
import com.doan.studyy.data.model.AuthSession;
import com.doan.studyy.data.model.RegisterResult;
import com.doan.studyy.data.model.StudyActivityType;
import com.doan.studyy.data.model.StudySession;
import com.doan.studyy.data.model.StudySessionStatus;
import com.doan.studyy.data.model.TotpConfirmResult;

import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.util.Map;

import okhttp3.HttpUrl;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

/**
 * Kiem tra {@link ApiService} gui dung method, duong dan va body cho tung
 * endpoint — hop dong duoc mo ta trong {@code docs/API.md} va
 * {@code docs/API-STUDY.md}.
 *
 * <p>Test nay bat loi go sai ten field JSON hoac sai duong dan, nhung thu ma
 * trinh bien dich khong the phat hien: Retrofit chi kiem tra chuoi trong
 * annotation luc chay.
 */
public class ApiServiceTest {

    private MockWebServer server;
    private ApiClient client;
    private ApiService api;
    private ApiClientTest.FakeTokenStore tokenStore;

    @Before
    public void setUp() throws Exception {
        server = new MockWebServer();
        server.start();
        tokenStore = new ApiClientTest.FakeTokenStore();
        tokenStore.accessToken = "token-1";
        tokenStore.refreshToken = "refresh-1";

        HttpUrl baseUrl = server.url("/api/v1/");
        client = ApiClient.create(baseUrl, tokenStore);
        ApiClient.setInstanceForTest(client);
        api = client.api();
    }

    @After
    public void tearDown() {
        ApiClient.setInstanceForTest(null);
        try {
            server.shutdown();
        } catch (IOException ignored) {
            // khong anh huong ket qua
        }
    }

    // --------------------------------------------------------------- dang ky

    @Test
    public void registerSendsEmailAndAllRequiredFields() throws Exception {
        enqueueOk("{\"userId\":12,\"phoneNumber\":\"0901234567\",\"email\":\"an@example.com\","
                + "\"phoneVerified\":false,\"verificationRequired\":true,"
                + "\"totp\":{\"secret\":\"ABC\",\"otpauthUri\":\"otpauth://x\"}}");

        RegisterResult result = api.register(new RegisterBody(
                "Nguyễn", "An", "0901234567", "an@example.com", "MatKhau123", "MatKhau123", true
        )).execute();

        assertNotNull(result);
        assertEquals(12L, result.getUserId());
        assertEquals("an@example.com", result.getEmail());
        assertTrue(result.isVerificationRequired());

        RecordedRequest request = server.takeRequest();
        assertEquals("POST", request.getMethod());
        assertEquals("/api/v1/auth/register", request.getPath());
        assertNull("Endpoint công khai không được gửi Bearer",
                request.getHeader("Authorization"));

        JSONObject body = new JSONObject(request.getBody().readUtf8());
        assertEquals("Nguyễn", body.getString("lastName"));
        assertEquals("An", body.getString("firstName"));
        assertEquals("0901234567", body.getString("phoneNumber"));
        assertEquals("an@example.com", body.getString("email"));
        assertEquals("MatKhau123", body.getString("password"));
        assertEquals("MatKhau123", body.getString("confirmPassword"));
        assertTrue(body.getBoolean("acceptedTerms"));
    }

    @Test
    public void confirmTotpSendsPhoneAndCode() throws Exception {
        enqueueOk("{\"totpEnabled\":true,\"phoneVerified\":true,"
                + "\"recoveryCodes\":[\"A\",\"B\"]}");

        TotpConfirmResult result = api.confirmTotp("0901234567", "123456").execute();

        assertTrue(result.isTotpEnabled());
        assertEquals(2, result.getRecoveryCodes().size());

        RecordedRequest request = server.takeRequest();
        assertEquals("/api/v1/auth/totp/confirm", request.getPath());
        JSONObject body = new JSONObject(request.getBody().readUtf8());
        assertEquals("0901234567", body.getString("phoneNumber"));
        assertEquals("123456", body.getString("code"));
    }

    // ------------------------------------------------------------- dang nhap

    @Test
    public void loginByPhoneSendsOnlyPhoneNumber() throws Exception {
        enqueueOk("{\"accessToken\":\"a\",\"refreshToken\":\"b\",\"expiresInSeconds\":900}");

        AuthSession session = api.login(LoginBody.byPhone("0901234567", "MatKhau123")).execute();

        assertEquals("a", session.getAccessToken());

        JSONObject body = new JSONObject(server.takeRequest().getBody().readUtf8());
        assertEquals("0901234567", body.getString("phoneNumber"));
        assertEquals("MatKhau123", body.getString("password"));
        assertFalse("Gson không được gửi email:null", body.has("email"));
    }

    @Test
    public void loginByEmailOmitsPhoneNumber() throws Exception {
        enqueueOk("{\"accessToken\":\"a\",\"refreshToken\":\"b\"}");

        api.login(LoginBody.byEmail("an@example.com", "MatKhau123")).execute();

        JSONObject body = new JSONObject(server.takeRequest().getBody().readUtf8());
        assertEquals("an@example.com", body.getString("email"));
        assertEquals("MatKhau123", body.getString("password"));
        assertFalse("Gson không được gửi phoneNumber:null", body.has("phoneNumber"));
    }

    @Test
    public void logoutSendsRefreshTokenWithoutBearer() throws Exception {
        enqueueOkNullData();

        assertNull(api.logout("refresh-1").execute());

        RecordedRequest request = server.takeRequest();
        assertEquals("POST", request.getMethod());
        assertEquals("/api/v1/auth/logout", request.getPath());
        assertNull(request.getHeader("Authorization"));
        assertEquals("refresh-1",
                new JSONObject(request.getBody().readUtf8()).getString("refreshToken"));
    }

    @Test
    public void meSendsBearerToken() throws Exception {
        enqueueOk("{\"id\":12,\"phoneNumber\":\"0901234567\"}");

        assertEquals(12L, api.me().execute().getId());

        RecordedRequest request = server.takeRequest();
        assertEquals("GET", request.getMethod());
        assertEquals("/api/v1/auth/me", request.getPath());
        assertEquals("Bearer token-1", request.getHeader("Authorization"));
    }

    // --------------------------------------------------------------- mat khau

    @Test
    public void forgotPasswordSendsPhone() throws Exception {
        enqueueOkNullData();

        api.forgotPassword("0901234567").execute();

        RecordedRequest request = server.takeRequest();
        assertEquals("/api/v1/auth/password/forgot", request.getPath());
        assertEquals("0901234567",
                new JSONObject(request.getBody().readUtf8()).getString("phoneNumber"));
    }

    @Test
    public void resetPasswordSendsCodeAndBothPasswords() throws Exception {
        enqueueOkNullData();

        api.resetPassword("0901234567", "ABCDE-FGHIJ", "Moi123", "Moi123").execute();

        JSONObject body = new JSONObject(server.takeRequest().getBody().readUtf8());
        assertEquals("0901234567", body.getString("phoneNumber"));
        assertEquals("ABCDE-FGHIJ", body.getString("code"));
        assertEquals("Moi123", body.getString("newPassword"));
        assertEquals("Moi123", body.getString("confirmPassword"));
    }

    @Test
    public void changePasswordWithoutCurrentPasswordOmitsTheField() throws Exception {
        enqueueOkNullData();

        api.changePassword("Moi123", "Moi123", null).execute();

        RecordedRequest request = server.takeRequest();
        assertEquals("/api/v1/auth/password/change", request.getPath());
        assertEquals("Bearer token-1", request.getHeader("Authorization"));

        JSONObject body = new JSONObject(request.getBody().readUtf8());
        assertEquals("Moi123", body.getString("newPassword"));
        // Tai khoan Google chua dat mat khau: gui currentPassword:null se bi
        // backend hieu la "doi mat khau sai mat khau hien tai".
        assertFalse(body.has("currentPassword"));
    }

    @Test
    public void changePasswordWithCurrentPasswordSendsIt() throws Exception {
        enqueueOkNullData();

        api.changePassword("Moi123", "Moi123", "Cu123").execute();

        JSONObject body = new JSONObject(server.takeRequest().getBody().readUtf8());
        assertEquals("Cu123", body.getString("currentPassword"));
    }

    // ---------------------------------------------------------------- google

    @Test
    public void googleLoginSendsIdToken() throws Exception {
        enqueueOk("{\"onboardingRequired\":false,\"nextStep\":\"DONE\","
                + "\"session\":{\"accessToken\":\"a\",\"refreshToken\":\"b\"}}");

        api.loginWithGoogle("google-id-token").execute();

        RecordedRequest request = server.takeRequest();
        assertEquals("/api/v1/auth/oauth/google", request.getPath());
        assertEquals("google-id-token",
                new JSONObject(request.getBody().readUtf8()).getString("idToken"));
    }

    @Test
    public void phoneLinkOmitsBlankNames() throws Exception {
        enqueueOk("{\"userId\":21,\"phoneNumber\":\"0901234567\"}");

        api.linkGooglePhone("link-1", "0901234567", "  ", "").execute();

        JSONObject body = new JSONObject(server.takeRequest().getBody().readUtf8());
        assertEquals("link-1", body.getString("linkToken"));
        assertEquals("0901234567", body.getString("phoneNumber"));
        assertFalse(body.has("lastName"));
        assertFalse(body.has("firstName"));
    }

    @Test
    public void phoneLinkResumeSendsOnlyLinkToken() throws Exception {
        enqueueOk("{\"userId\":21,\"totp\":{\"secret\":\"ABC\"}}");

        api.resumeGooglePhoneLink("link-1").execute();

        RecordedRequest request = server.takeRequest();
        assertEquals("/api/v1/auth/oauth/google/phone/resume", request.getPath());
        JSONObject body = new JSONObject(request.getBody().readUtf8());
        assertEquals("link-1", body.getString("linkToken"));
        assertFalse(body.has("phoneNumber"));
    }

    @Test
    public void googlePhoneConfirmSendsLinkTokenAndCode() throws Exception {
        enqueueOk("{\"session\":{\"accessToken\":\"a\",\"refreshToken\":\"b\"},"
                + "\"totpEnabled\":true,\"phoneVerified\":true,\"recoveryCodes\":[]}");

        api.confirmGooglePhoneLink("link-1", "123456").execute();

        JSONObject body = new JSONObject(server.takeRequest().getBody().readUtf8());
        assertEquals("link-1", body.getString("linkToken"));
        assertEquals("123456", body.getString("code"));
    }

    // ------------------------------------------------------------- tai khoan

    @Test
    public void updateProfileSendsPutAndBearerToken() throws Exception {
        enqueueOk("{\"id\":12,\"phoneNumber\":\"0901234567\",\"email\":\"an@example.com\","
                + "\"firstName\":\"Bình\",\"lastName\":\"Trần\",\"avatarUrl\":\"https://example.com/a.png\","
                + "\"phoneVerified\":true,\"totpEnabled\":true,\"hasPassword\":true}");

        User user = api.updateProfile("Bình", "Trần", "https://example.com/a.png").execute();

        assertNotNull(user);
        assertEquals("Bình", user.getFirstName());
        assertEquals("Trần", user.getLastName());
        assertEquals("https://example.com/a.png", user.getAvatarUrl());

        RecordedRequest request = server.takeRequest();
        assertEquals("PUT", request.getMethod());
        assertEquals("/api/v1/users/me", request.getPath());
        assertEquals("Bearer token-1", request.getHeader("Authorization"));

        JSONObject body = new JSONObject(request.getBody().readUtf8());
        assertEquals("Bình", body.getString("firstName"));
        assertEquals("Trần", body.getString("lastName"));
        assertEquals("https://example.com/a.png", body.getString("avatarUrl"));
    }

    @Test
    public void deleteAccountSendsPassword() throws Exception {
        enqueueOkNullData();

        api.deleteAccount("MatKhau123").execute();

        RecordedRequest request = server.takeRequest();
        assertEquals("DELETE", request.getMethod());
        assertEquals("/api/v1/users/me", request.getPath());
        assertEquals("MatKhau123",
                new JSONObject(request.getBody().readUtf8()).getString("password"));
    }

    @Test
    public void deleteAccountSendsEmptyPasswordForGoogleAccounts() throws Exception {
        enqueueOkNullData();

        api.deleteAccount(null).execute();

        JSONObject body = new JSONObject(server.takeRequest().getBody().readUtf8());
        assertTrue(body.has("password"));
        assertEquals("", body.getString("password"));
    }

    @Test
    public void healthIsPublicGet() throws Exception {
        enqueueOk("{\"status\":\"UP\",\"time\":\"2026-11-08T01:23:45Z\"}");

        Map<String, Object> data = api.health().execute();

        assertEquals("UP", data.get("status"));

        RecordedRequest request = server.takeRequest();
        assertEquals("GET", request.getMethod());
        assertEquals("/api/v1/health", request.getPath());
        assertNull(request.getHeader("Authorization"));
    }

    // ================================================================== study

    @Test
    public void startStudySessionSendsActivityType() throws Exception {
        enqueueOk(studyJson("{\"sessionId\":41,\"status\":\"WAITING\","
                + "\"activityType\":\"OUTSIDE_STUDY\",\"totalActiveSeconds\":0}"));

        StudySession session = api.startStudySession(StudyActivityType.OUTSIDE_STUDY).execute();

        assertEquals(41L, session.getSessionId());
        assertEquals(StudySessionStatus.WAITING, session.getStatus());
        assertFalse(session.isCounting());

        RecordedRequest request = server.takeRequest();
        assertEquals("POST", request.getMethod());
        assertEquals("/api/v1/study-sessions/start", request.getPath());
        assertEquals("Bearer token-1", request.getHeader("Authorization"));
        assertEquals("OUTSIDE_STUDY",
                new JSONObject(request.getBody().readUtf8()).getString("activityType"));
    }

    @Test
    public void faceDownAndPickUpUsePathVariable() throws Exception {
        enqueueOk(studyJson("{\"sessionId\":41,\"status\":\"STUDYING\","
                + "\"totalActiveSeconds\":0,\"serverTime\":\"2026-11-09T07:14:41Z\"}"));
        enqueueOk(studyJson("{\"sessionId\":41,\"status\":\"PAUSED\","
                + "\"totalActiveSeconds\":75,\"closedReason\":null}"));

        StudySession studying = api.faceDown(41).execute();
        assertTrue(studying.isCounting());

        StudySession paused = api.pickUp(41).execute();
        assertEquals(75L, paused.getTotalActiveSeconds());
        assertFalse(paused.isCounting());

        RecordedRequest faceDown = server.takeRequest();
        assertEquals("POST", faceDown.getMethod());
        assertEquals("/api/v1/study-sessions/41/face-down", faceDown.getPath());

        RecordedRequest pickUp = server.takeRequest();
        assertEquals("/api/v1/study-sessions/41/pick-up", pickUp.getPath());
    }

    @Test
    public void heartbeatAndEndTargetSessionId() throws Exception {
        enqueueOk(studyJson("{\"sessionId\":41,\"status\":\"STUDYING\","
                + "\"totalActiveSeconds\":120,\"serverTime\":\"2026-11-09T07:16:41Z\"}"));
        enqueueOk(studyJson("{\"sessionId\":41,\"status\":\"COMPLETED\","
                + "\"totalActiveSeconds\":180,\"closedReason\":\"MANUAL\"}"));

        api.heartbeat(41).execute();
        StudySession closed = api.endStudySession(41).execute();

        assertEquals(StudySessionStatus.COMPLETED, closed.getStatus());
        assertTrue(closed.isFinished());

        assertEquals("/api/v1/study-sessions/41/heartbeat", server.takeRequest().getPath());
        assertEquals("/api/v1/study-sessions/41/end", server.takeRequest().getPath());
    }

    @Test
    public void heartbeatActiveReturnsNullWhenNoSession() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(204));

        assertNull(api.heartbeatActive().execute());

        assertEquals("/api/v1/study-sessions/active/heartbeat",
                server.takeRequest().getPath());
    }

    @Test
    public void activeStudySessionReturnsNullOnNoContent() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(204));

        assertNull(api.activeStudySession().execute());

        assertEquals("GET", server.takeRequest().getMethod());
    }

    @Test
    public void staleSessionIsMarkedAsClosedBySweeper() throws Exception {
        enqueueOk(studyJson("{\"sessionId\":41,\"status\":\"COMPLETED\","
                + "\"totalActiveSeconds\":300,\"closedReason\":\"STALE\"}"));

        StudySession session = api.activeStudySession().execute();

        assertTrue(session.isFinished());
        assertTrue(session.isClosedAsStale());
    }

    @Test
    public void activeOutsideStudyUsesDedicatedPath() throws Exception {
        enqueueOk(studyJson("{\"sessionId\":41,\"status\":\"WAITING\","
                + "\"activityType\":\"OUTSIDE_STUDY\"}"));

        api.activeOutsideStudy().execute();

        RecordedRequest request = server.takeRequest();
        assertEquals("GET", request.getMethod());
        assertEquals("/api/v1/study-sessions/active/outside-study", request.getPath());
    }

    /** Duong dan phai duoc ghep dung khi base co '/' cuoi (nhu BuildConfig). */
    @Test
    public void trailingSlashInBaseUrlDoesNotDoubleSlash() throws Exception {
        enqueueOk("{\"status\":\"UP\"}");
        api.health().execute();
        assertEquals("/api/v1/health", server.takeRequest().getPath());
    }

    // ---------------------------------------------------------------- helper

    private void enqueueOk(String dataJson) {
        server.enqueue(new MockResponse()
                .setResponseCode(200)
                .setBody("{\"success\":true,\"message\":\"ok\",\"data\":" + dataJson + "}"));
    }

    /** Response thành công với {@code data = null} (endpoint không trả dữ liệu). */
    private void enqueueOkNullData() {
        server.enqueue(new MockResponse()
                .setResponseCode(200)
                .setBody("{\"success\":true,\"message\":\"ok\",\"data\":null}"));
    }

    private static String studyJson(String body) {
        return body;
    }
}
