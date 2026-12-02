package com.example.demo;

import com.example.demo.service.RefreshTokenService;
import com.example.demo.service.TotpService;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:studyy_session_contract"
                + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1"
})
class AuthSessionPersistenceIntegrationTest {

    private static final String PHONE = "0912345678";
    private static final String EMAIL = "inline-session@example.com";
    private static final String PASSWORD = "MatKhau123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TotpService totpService;

    @Autowired
    private RefreshTokenService refreshTokenService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void refreshStateLivesOnAuthSessionAndRotatesInPlace() throws Exception {
        assertEquals(
                1,
                jdbcTemplate.queryForObject(
                        """
                        SELECT COUNT(*)
                        FROM INFORMATION_SCHEMA.COLUMNS
                        WHERE LOWER(TABLE_NAME) = 'auth_sessions'
                          AND LOWER(COLUMN_NAME) = 'refresh_token_hash'
                        """,
                        Integer.class
                )
        );
        assertEquals(
                0,
                jdbcTemplate.queryForObject(
                        """
                        SELECT COUNT(*)
                        FROM INFORMATION_SCHEMA.TABLES
                        WHERE LOWER(TABLE_NAME) = 'refresh_tokens'
                        """,
                        Integer.class
                )
        );

        JsonNode registration = postJson(
                "/api/v1/auth/register",
                """
                {
                  "lastName": "Inline",
                  "firstName": "Session",
                  "phoneNumber": "%s",
                  "email": "%s",
                  "password": "%s",
                  "confirmPassword": "%s",
                  "acceptedTerms": true
                }
                """.formatted(PHONE, EMAIL, PASSWORD, PASSWORD),
                201
        );

        postJson(
                "/api/v1/auth/totp/confirm",
                """
                {"phoneNumber":"%s","code":"%s"}
                """.formatted(
                        PHONE,
                        totpService.generateCodeForStep(
                                registration.get("totp").get("secret").asText(),
                                totpService.currentTimeStep()
                        )
                ),
                200
        );

        JsonNode login = postJson(
                "/api/v1/auth/login",
                """
                {"phoneNumber":"%s","password":"%s"}
                """.formatted(PHONE, PASSWORD),
                200
        );

        String firstRefreshToken = login.get("refreshToken").asText();
        String firstHash = refreshTokenService.hashRefreshToken(firstRefreshToken);
        long sessionId = sessionIdForHash(firstHash);

        JsonNode refreshed = postJson(
                "/api/v1/auth/refresh",
                """
                {"refreshToken":"%s"}
                """.formatted(firstRefreshToken),
                200
        );

        String secondRefreshToken = refreshed.get("refreshToken").asText();
        String secondHash = refreshTokenService.hashRefreshToken(secondRefreshToken);

        assertNotEquals(firstRefreshToken, secondRefreshToken);
        assertEquals(0, countSessionsByHash(firstHash));
        assertEquals(sessionId, sessionIdForHash(secondHash));
        assertEquals(1, countSessionsByHash(secondHash));

        postJson(
                "/api/v1/auth/logout",
                """
                {"refreshToken":"%s"}
                """.formatted(secondRefreshToken),
                200
        );

        assertNotNull(
                jdbcTemplate.queryForObject(
                        "SELECT revoked_at FROM auth_sessions WHERE id = ?",
                        Object.class,
                        sessionId
                )
        );
    }

    private long sessionIdForHash(String hash) {
        Long id = jdbcTemplate.queryForObject(
                "SELECT id FROM auth_sessions WHERE refresh_token_hash = ?",
                Long.class,
                hash
        );
        assertNotNull(id);
        return id;
    }

    private int countSessionsByHash(String hash) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM auth_sessions WHERE refresh_token_hash = ?",
                Integer.class,
                hash
        );
    }

    private JsonNode postJson(
            String path,
            String body,
            int expectedStatus
    ) throws Exception {
        String response = mockMvc.perform(
                        post(path)
                                .contentType(APPLICATION_JSON)
                                .content(body)
                )
                .andExpect(status().is(expectedStatus))
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode root = objectMapper.readTree(response);
        return root.has("data") && !root.get("data").isNull()
                ? root.get("data")
                : root;
    }
}
