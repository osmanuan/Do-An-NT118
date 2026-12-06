package com.studyy.meeting.controller;

import com.studyy.meeting.exception.GlobalExceptionHandler;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import com.jayway.jsonpath.JsonPath;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.studyy.meeting.security.GroupMembershipClient;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.util.Date;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class MeetingControllerTest {

    private static final Principal USER = new UsernamePasswordAuthenticationToken("42", null);

    @Autowired
    private MeetingController controller;

    @Autowired
    private GlobalExceptionHandler advice;

    @MockitoBean
    private GroupMembershipClient groups;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        when(groups.isMember(anyString(), eq(7L))).thenReturn(true);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(advice)
                .build();
    }

    @Test
    void tokenIsSignedWithRoomGrant() throws Exception {

        String body = mockMvc.perform(post("/api/v1/meetings/token").principal(USER).header("Authorization", "Bearer tok")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"room\":\"group-7\",\"displayName\":\"An\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.url").value("wss://livekit.test"))
                .andExpect(jsonPath("$.data.identity").value("42"))
                .andReturn().getResponse().getContentAsString();

        String token = JsonPath.read(body, "$.data.token");

        Claims claims = Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(
                        "test-secret-test-secret-test-secret-12345".getBytes(StandardCharsets.UTF_8)))
                .build()
                .parseSignedClaims(token)
                .getPayload();

        assertEquals("testkey", claims.getIssuer());
        assertEquals("42", claims.getSubject());
        assertEquals("An", claims.get("name"));
        Map<?, ?> video = claims.get("video", Map.class);
        assertEquals("group-7", video.get("room"));
        assertEquals(Boolean.TRUE, video.get("roomJoin"));
        assertTrue(claims.getExpiration().after(new Date()));
    }

    @Test
    void nonMemberGets403() throws Exception {

        mockMvc.perform(post("/api/v1/meetings/token").principal(USER)
                        .header("Authorization", "Bearer tok")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"room\":\"group-8\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void roomThatIsNotAGroupReturns400() throws Exception {

        mockMvc.perform(post("/api/v1/meetings/token").principal(USER)
                        .header("Authorization", "Bearer tok")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"room\":\"nt118-nhom15\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void groupServiceDownReturns503() throws Exception {
        when(groups.isMember(anyString(), eq(9L))).thenThrow(new IllegalStateException("down"));

        mockMvc.perform(post("/api/v1/meetings/token").principal(USER)
                        .header("Authorization", "Bearer tok")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"room\":\"group-9\"}"))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void badRoomNameReturns400() throws Exception {

        mockMvc.perform(post("/api/v1/meetings/token").principal(USER).header("Authorization", "Bearer tok")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"room\":\"a b/../c\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void blankRoomReturns400() throws Exception {

        mockMvc.perform(post("/api/v1/meetings/token").principal(USER).header("Authorization", "Bearer tok")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"room\":\" \"}"))
                .andExpect(status().isBadRequest());
    }
}
