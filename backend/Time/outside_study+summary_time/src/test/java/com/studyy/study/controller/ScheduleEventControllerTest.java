package com.studyy.study.controller;

import com.studyy.study.exception.GlobalExceptionHandler;
import com.studyy.study.repository.ScheduleEventRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;

import java.security.Principal;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ScheduleEventControllerTest {

    private static final String BASE = "/api/v1/schedule-events";
    private static final Principal USER =
            new UsernamePasswordAuthenticationToken("8001", null);
    private static final Principal OTHER =
            new UsernamePasswordAuthenticationToken("8002", null);

    @Autowired
    private ScheduleEventController controller;

    @Autowired
    private GlobalExceptionHandler advice;

    @Autowired
    private ScheduleEventRepository repository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(advice)
                .build();
    }

    private static String body(String title, String start, String end) {
        return """
                {"title":"%s","startAt":"%s","endAt":"%s",
                 "colorKey":1,"recurrence":"NONE","weekdays":[]}
                """.formatted(title, start, end);
    }

    private static final String START = "2026-12-01T01:00:00Z";
    private static final String END = "2026-12-01T02:00:00Z";

    @Test
    void putCreatesWithEnvelopeAndKeepsClientId() throws Exception {

        String id = UUID.randomUUID().toString();

        mockMvc.perform(put(BASE + "/" + id).principal(USER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("Hoc toan", START, END)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(id))
                .andExpect(jsonPath("$.data.title").value("Hoc toan"))
                .andExpect(jsonPath("$.data.source").value("APP"));
    }

    @Test
    void blankTitleReturns400() throws Exception {

        mockMvc.perform(put(BASE + "/" + UUID.randomUUID()).principal(USER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("  ", START, END)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void endBeforeStartReturns400() throws Exception {

        mockMvc.perform(put(BASE + "/" + UUID.randomUUID()).principal(USER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("x", END, START)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void invalidUuidReturns400() throws Exception {

        mockMvc.perform(put(BASE + "/khong-phai-uuid").principal(USER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("x", START, END)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listReturnsOnlyOwnEventsInRange() throws Exception {

        mockMvc.perform(put(BASE + "/" + UUID.randomUUID()).principal(USER)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body("cua toi", START, END)));
        mockMvc.perform(put(BASE + "/" + UUID.randomUUID()).principal(OTHER)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body("cua ho", START, END)));

        mockMvc.perform(get(BASE).principal(USER)
                        .param("from", "2026-11-30T00:00:00Z")
                        .param("to", "2026-12-07T00:00:00Z"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].title").value("cua toi"));
    }

    @Test
    void deleteReturns204AndOtherUserGets404() throws Exception {

        String id = UUID.randomUUID().toString();

        mockMvc.perform(put(BASE + "/" + id).principal(OTHER)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body("cua ho", START, END)));

        mockMvc.perform(delete(BASE + "/" + id).principal(USER))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete(BASE + "/" + id).principal(OTHER))
                .andExpect(status().isNoContent());
    }

    @Test
    void syncReturnsMappingsAndDeletedCount() throws Exception {

        String json = """
                {"events":[{"externalId":"42","event":
                  {"title":"Tu lich may","startAt":"%s","endAt":"%s",
                   "colorKey":0,"recurrence":"NONE","weekdays":[]}}],
                 "deletedExternalIds":["999"]}
                """.formatted(START, END);

        mockMvc.perform(post(BASE + "/sync").principal(USER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mappings.length()").value(1))
                .andExpect(jsonPath("$.data.mappings[0].externalId").value("42"))
                .andExpect(jsonPath("$.data.mappings[0].id").isString())
                .andExpect(jsonPath("$.data.deleted").value(0));
    }
}
