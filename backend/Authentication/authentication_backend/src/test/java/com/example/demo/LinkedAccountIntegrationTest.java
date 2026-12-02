package com.example.demo;

import com.example.demo.entity.User;
import com.example.demo.repository.UserRepository;
import com.example.demo.service.GoogleTokenVerifier;
import com.example.demo.service.TotpService;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Kiem thu "Tai khoan lien ket": doi so dien thoai (can TOTP) va lien ket
 * Google (chi mot lan).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:studyy_linked_test"
                + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1"
})
class LinkedAccountIntegrationTest {

    private static final String PHONE = "0938777101";
    private static final String NEW_PHONE = "0938777103";
    private static final String OTHER_PHONE = "0938777102";
    private static final String PASSWORD = "MatKhau123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TotpService totpService;

    @Autowired
    private UserRepository userRepository;

    @MockitoBean
    private GoogleTokenVerifier googleTokenVerifier;

    private static String secret;
    private static String otherSecret;
    private static String accessToken;
    private static String currentPhone = PHONE;

    @Test
    @Order(1)
    void setUpAccounts() throws Exception {

        secret = registerAndConfirm(PHONE, "linked.a@example.com");
        otherSecret = registerAndConfirm(OTHER_PHONE, "linked.b@example.com");

        JsonNode login = postJson(
                "/api/v1/auth/login",
                """
                {"phoneNumber": "%s", "password": "%s"}
                """.formatted(PHONE, PASSWORD),
                200
        );

        accessToken = login.get("accessToken").asText();
    }

    @Test
    @Order(2)
    void changePhoneWithoutTokenIsUnauthorized() throws Exception {

        mockMvc.perform(
                        put("/api/v1/users/me/phone")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {"newPhone": "%s", "code": "123456"}
                                        """.formatted(NEW_PHONE))
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    @Order(3)
    void changePhoneWithWrongCodeIsRejectedAndPhoneUnchanged() throws Exception {

        changePhone(NEW_PHONE, "000000", 400);

        assertEquals(PHONE, me().get("phoneNumber").asText());
    }

    @Test
    @Order(4)
    void changePhoneRejectsInvalidFormat() throws Exception {

        freshStep();
        changePhone("12345", validCode(), 400);

        assertEquals(PHONE, me().get("phoneNumber").asText());
    }

    @Test
    @Order(5)
    void changePhoneRejectsNumberUsedByAnotherAccount() throws Exception {

        freshStep();
        changePhone(OTHER_PHONE, validCode(), 409);

        assertEquals(PHONE, me().get("phoneNumber").asText());
    }

    @Test
    @Order(6)
    void changePhoneWithValidCodeUpdatesPhone() throws Exception {

        freshStep();
        JsonNode data = changePhone(NEW_PHONE, validCode(), 200);

        assertEquals(NEW_PHONE, data.get("phoneNumber").asText());

        // Doi so phai thu hoi moi phien: access token cu bi tu choi ngay.
        mockMvc.perform(
                        get("/api/v1/auth/me")
                                .header("Authorization", "Bearer " + accessToken)
                )
                .andExpect(status().isUnauthorized());

        currentPhone = NEW_PHONE;

        accessToken = postJson(
                "/api/v1/auth/login",
                """
                {"phoneNumber": "%s", "password": "%s"}
                """.formatted(NEW_PHONE, PASSWORD),
                200
        ).get("accessToken").asText();

        assertEquals(NEW_PHONE, me().get("phoneNumber").asText());
    }

    @Test
    @Order(7)
    void sameCodeCannotBeReused() throws Exception {

        // Ma vua dung o buoc 6: khong freshStep() nen la replay.
        changePhone("0938777104", validCode(), 400);

        assertEquals(NEW_PHONE, me().get("phoneNumber").asText());
    }

    @Test
    @Order(8)
    void profileReportsGoogleNotLinkedYet() throws Exception {

        assertFalse(me().get("googleLinked").asBoolean());
    }

    @Test
    @Order(9)
    void linkGoogleOnce() throws Exception {

        when(googleTokenVerifier.verify("token-1")).thenReturn(identity("sub-linked-1"));

        JsonNode data = linkGoogle("token-1", 200);

        assertTrue(data.get("googleLinked").asBoolean());
        assertTrue(me().get("googleLinked").asBoolean());
    }

    @Test
    @Order(10)
    void linkedGoogleCannotBeChanged() throws Exception {

        when(googleTokenVerifier.verify("token-2")).thenReturn(identity("sub-linked-2"));

        linkGoogle("token-2", 409);

        User user = userRepository.findByPhoneNumber(currentPhone).orElseThrow();

        assertEquals("sub-linked-1", user.getGoogleSub());
    }

    @Test
    @Order(11)
    void setPasswordForGoogleAccountNeedsTotp() throws Exception {

        // Tai khoan chua co mat khau (nhu tai khoan tao bang Google).
        User other = userRepository.findByPhoneNumber(OTHER_PHONE).orElseThrow();
        other.setPasswordHash(null);
        other.setTotpLastUsedStep(null);
        userRepository.saveAndFlush(other);

        // Khong dang nhap bang mat khau duoc nua: tao phien truc tiep.
        String bearer = bearerFor(other);

        // Thieu ma TOTP -> 400, mat khau van chua duoc dat.
        setPassword(bearer, null, 400);
        assertEquals(null,
                userRepository.findByPhoneNumber(OTHER_PHONE).orElseThrow().getPasswordHash());

        // Sai ma -> 400.
        setPassword(bearer, "000000", 400);
        assertEquals(null,
                userRepository.findByPhoneNumber(OTHER_PHONE).orElseThrow().getPasswordHash());

        // Dung ma -> 200 va access token cu bi thu hoi.
        String code = totpService.generateCodeForStep(
                otherSecret, totpService.currentTimeStep());
        setPassword(bearer, code, 200);

        assertTrue(userRepository.findByPhoneNumber(OTHER_PHONE)
                .orElseThrow().getPasswordHash() != null);

        mockMvc.perform(
                        get("/api/v1/auth/me")
                                .header("Authorization", "Bearer " + bearer)
                )
                .andExpect(status().isUnauthorized());
    }

    // ------------------------------------------------------------------

    @Autowired
    private com.example.demo.service.JwtService jwtService;

    @Autowired
    private com.example.demo.repository.AuthSessionRepository authSessionRepository;

    /** Tao phien cho tai khoan va tra ve access token, bo qua buoc dang nhap. */
    private String bearerFor(User user) {

        com.example.demo.entity.AuthSession session =
                new com.example.demo.entity.AuthSession();
        session.setUser(user);
        // Gia tri 64 ky tu hex, dung dinh dang SHA-256 cua cot that.
        session.setRefreshTokenHash(
                String.format("%064x", user.getId())
        );
        session.setExpiresAt(java.time.OffsetDateTime.now().plusDays(1));
        session = authSessionRepository.saveAndFlush(session);

        return jwtService.generateAccessToken(user, session.getId());
    }

    private void setPassword(String bearer, String totp, int expected) throws Exception {

        String totpField = totp == null ? "" : ",\"totpCode\":\"" + totp + "\"";

        mockMvc.perform(
                        post("/api/v1/auth/password/change")
                                .header("Authorization", "Bearer " + bearer)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"newPassword\":\"MatKhauMoi123\","
                                        + "\"confirmPassword\":\"MatKhauMoi123\""
                                        + totpField + "}")
                )
                .andExpect(status().is(expected));
    }

    private GoogleTokenVerifier.GoogleIdentity identity(String sub) {
        return new GoogleTokenVerifier.GoogleIdentity(
                sub, "linked.google@gmail.com", true, "A", "B", null);
    }

    /** Bo dem replay de co the dung lai ma cua buoc thoi gian hien tai. */
    private void freshStep() {

        User user = userRepository.findByPhoneNumber(currentPhone).orElseThrow();

        user.setTotpLastUsedStep(null);
        user.setTotpFailedAttempts(0);
        user.setTotpLockedUntil(null);
        userRepository.saveAndFlush(user);
    }

    private String validCode() {
        return totpService.generateCodeForStep(
                secret, totpService.currentTimeStep());
    }

    private String registerAndConfirm(String phone, String email) throws Exception {

        JsonNode register = postJson(
                "/api/v1/auth/register",
                """
                {
                  "lastName": "Tran",
                  "firstName": "Anh",
                  "phoneNumber": "%s",
                  "email": "%s",
                  "password": "%s",
                  "confirmPassword": "%s",
                  "acceptedTerms": true
                }
                """.formatted(phone, email, PASSWORD, PASSWORD),
                201
        );

        String totpSecret = register.get("totp").get("secret").asText();

        postJson(
                "/api/v1/auth/totp/confirm",
                """
                {"phoneNumber": "%s", "code": "%s"}
                """.formatted(phone, totpService.generateCodeForStep(
                        totpSecret, totpService.currentTimeStep())),
                200
        );

        return totpSecret;
    }

    private JsonNode me() throws Exception {

        MvcResult result = mockMvc.perform(
                        get("/api/v1/auth/me")
                                .header("Authorization", "Bearer " + accessToken)
                )
                .andExpect(status().isOk())
                .andReturn();

        return objectMapper
                .readTree(result.getResponse().getContentAsString())
                .get("data");
    }

    private JsonNode changePhone(String newPhone, String code, int expected)
            throws Exception {

        return send(
                put("/api/v1/users/me/phone")
                        .header("Authorization", "Bearer " + accessToken),
                """
                {"newPhone": "%s", "code": "%s"}
                """.formatted(newPhone, code),
                expected
        );
    }

    private JsonNode linkGoogle(String idToken, int expected) throws Exception {

        return send(
                post("/api/v1/users/me/google")
                        .header("Authorization", "Bearer " + accessToken),
                """
                {"idToken": "%s"}
                """.formatted(idToken),
                expected
        );
    }

    private JsonNode postJson(String path, String body, int expected)
            throws Exception {

        return send(post(path), body, expected);
    }

    private JsonNode send(
            org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request,
            String body,
            int expected
    ) throws Exception {

        MvcResult result = mockMvc.perform(
                        request.contentType(MediaType.APPLICATION_JSON)
                                .content(body)
                )
                .andExpect(status().is(expected))
                .andReturn();

        JsonNode root = objectMapper.readTree(
                result.getResponse().getContentAsString());

        return root.has("data") && !root.get("data").isNull()
                ? root.get("data")
                : root;
    }
}
