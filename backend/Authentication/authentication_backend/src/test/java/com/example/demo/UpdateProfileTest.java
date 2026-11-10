package com.example.demo;

import com.example.demo.service.TotpService;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UpdateProfileTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TotpService totpService;

    private String createVerifiedUserAndLogin(String phone, String email, String password) throws Exception {
        // Register
        MvcResult regResult = mockMvc.perform(
                post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {
                          "lastName": "Nguyễn",
                          "firstName": "Văn",
                          "phoneNumber": "%s",
                          "email": "%s",
                          "password": "%s",
                          "confirmPassword": "%s",
                          "acceptedTerms": true
                        }
                        """.formatted(phone, email, password, password))
        ).andExpect(status().isCreated()).andReturn();

        JsonNode regData = readData(regResult);
        String secret = regData.get("totp").get("secret").asText();
        String code = totpService.generateCodeForStep(secret, totpService.currentTimeStep());

        // Confirm
        mockMvc.perform(
                post("/api/v1/auth/totp/confirm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {"phoneNumber": "%s", "code": "%s"}
                        """.formatted(phone, code))
        ).andExpect(status().isOk());

        // Login
        MvcResult loginResult = mockMvc.perform(
                post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {"phoneNumber": "%s", "password": "%s"}
                        """.formatted(phone, password))
        ).andExpect(status().isOk()).andReturn();

        JsonNode loginData = readData(loginResult);
        return loginData.get("accessToken").asText();
    }

    @Test
    void updateProfileRequiresAuth() throws Exception {
        mockMvc.perform(
                put("/api/v1/users/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {"firstName": "Minh", "lastName": "Lê", "avatarUrl": "https://example.com/avatar.jpg"}
                        """)
        ).andExpect(status().isUnauthorized());
    }

    @Test
    void updateProfileWithPutAndPatchUpdatesData() throws Exception {
        String token = createVerifiedUserAndLogin("0981112233", "user.update@example.com", "MatKhau123");

        // PUT update name and avatar
        MvcResult putResult = mockMvc.perform(
                put("/api/v1/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {"firstName": "Minh", "lastName": "Lê", "avatarUrl": "https://example.com/a.png"}
                        """)
        ).andExpect(status().isOk()).andReturn();

        JsonNode putData = readData(putResult);
        assertEquals("Minh", putData.get("firstName").asText());
        assertEquals("Lê", putData.get("lastName").asText());
        assertEquals("https://example.com/a.png", putData.get("avatarUrl").asText());

        // Verify GET /auth/me reflects the update
        MvcResult meResult = mockMvc.perform(
                get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + token)
        ).andExpect(status().isOk()).andReturn();

        JsonNode meData = readData(meResult);
        assertEquals("Minh", meData.get("firstName").asText());
        assertEquals("Lê", meData.get("lastName").asText());
        assertEquals("https://example.com/a.png", meData.get("avatarUrl").asText());

        // PATCH only firstName
        MvcResult patchResult = mockMvc.perform(
                patch("/api/v1/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {"firstName": "Hoàng"}
                        """)
        ).andExpect(status().isOk()).andReturn();

        JsonNode patchData = readData(patchResult);
        assertEquals("Hoàng", patchData.get("firstName").asText());
        assertEquals("Lê", patchData.get("lastName").asText());
        assertEquals("https://example.com/a.png", patchData.get("avatarUrl").asText());
    }

    private JsonNode readData(MvcResult result) throws Exception {
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.get("data");
    }
}
