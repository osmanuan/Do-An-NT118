package com.example.demo;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Kiem tra quyen truy cap cac route Test duoc proxy qua Auth Service.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "app.test.base-url=http://127.0.0.1:1",
        "app.test.proxy.connect-timeout-ms=200",
        "app.test.proxy.read-timeout-ms=300"
})
class TestProxySecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void publicTestSearchDoesNotRequireBearerToken() throws Exception {
        // Proxy den Test Service offline se tra 503; quan trong la request
        // khong bi Auth Security chan bang 401.
        mockMvc.perform(get("/api/v1/public/tests").param("q", "algebra"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.data").value(org.hamcrest.Matchers.nullValue()));
    }

    @Test
    void privateTestAndAttemptRoutesRequireBearerToken() throws Exception {
        mockMvc.perform(get("/api/v1/tests/mine"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));

        mockMvc.perform(get("/api/v1/attempts/mine"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void invalidBearerTokenIsRejectedOnPrivateTestRoutes() throws Exception {
        mockMvc.perform(get("/api/v1/tests/mine")
                        .header("Authorization", "Bearer not-a-valid-jwt"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }
}
