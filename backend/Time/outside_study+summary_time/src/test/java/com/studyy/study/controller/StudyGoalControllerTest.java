package com.studyy.study.controller;

import com.studyy.study.exception.GlobalExceptionHandler;
import com.studyy.study.repository.StudyGoalRepository;
import com.studyy.study.repository.StudySessionRepository;
import com.studyy.study.repository.StudySessionSegmentRepository;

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
import java.time.LocalDate;
import java.time.ZoneId;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class StudyGoalControllerTest {

    private static final String BASE = "/api/v1/study-goals";
    private static final Principal USER =
            new UsernamePasswordAuthenticationToken("6001", null);
    private static final Principal OTHER =
            new UsernamePasswordAuthenticationToken("6002", null);

    @Autowired
    private StudyGoalController controller;

    @Autowired
    private GlobalExceptionHandler advice;

    @Autowired
    private StudyGoalRepository goalRepository;

    @Autowired
    private StudySessionRepository sessionRepository;

    @Autowired
    private StudySessionSegmentRepository segmentRepository;

    private MockMvc mockMvc;
    private LocalDate tomorrow;

    @BeforeEach
    void setUp() {

        segmentRepository.deleteAll();
        sessionRepository.deleteAll();
        goalRepository.deleteAll();

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(advice)
                .build();

        tomorrow = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).plusDays(1);
    }

    private String body(LocalDate date, String type, long seconds) {
        return """
                {"scope":"DAILY","goalDate":"%s","goalType":"%s",
                 "targetSeconds":%d,"targetCount":0,"repeatInDay":false}
                """.formatted(date, type, seconds);
    }

    @Test
    void createReturns201WithEnvelope() throws Exception {

        mockMvc.perform(post(BASE)
                        .principal(USER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(tomorrow, "FLASHCARD", 3600)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").isNumber())
                .andExpect(jsonPath("$.data.goalType").value("FLASHCARD"))
                .andExpect(jsonPath("$.data.targetSeconds").value(3600));
    }

    @Test
    void createWithPastDateReturns400() throws Exception {

        mockMvc.perform(post(BASE)
                        .principal(USER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(tomorrow.minusDays(5), "FLASHCARD", 60)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void createWithMissingTypeReturns400() throws Exception {

        mockMvc.perform(post(BASE)
                        .principal(USER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"scope\":\"DAILY\",\"goalDate\":\"" + tomorrow + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void duplicateReturns409() throws Exception {

        String json = body(tomorrow, "TEST", 60);

        mockMvc.perform(post(BASE).principal(USER)
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated());

        mockMvc.perform(post(BASE).principal(USER)
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isConflict());
    }

    @Test
    void listByDateReturnsGoals() throws Exception {

        mockMvc.perform(post(BASE).principal(USER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(tomorrow, "FLASHCARD", 600)))
                .andExpect(status().isCreated());

        mockMvc.perform(get(BASE).principal(USER)
                        .param("date", tomorrow.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].progressSeconds").value(0));
    }

    @Test
    void weekReturnsSevenDays() throws Exception {

        mockMvc.perform(get(BASE + "/week").principal(USER)
                        .param("start", tomorrow.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(7))
                .andExpect(jsonPath("$.data[0].hasGoal").value(false));
    }

    @Test
    void updateAndDeleteOwnGoal() throws Exception {

        String created = mockMvc.perform(post(BASE).principal(USER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(tomorrow, "FLASHCARD", 60)))
                .andReturn().getResponse().getContentAsString();

        String id = created.replaceAll(".*\"id\":(\\d+).*", "$1");

        mockMvc.perform(put(BASE + "/" + id).principal(USER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetSeconds\":900,\"targetCount\":3,\"repeatInDay\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.targetSeconds").value(900))
                .andExpect(jsonPath("$.data.repeatInDay").value(true));

        mockMvc.perform(delete(BASE + "/" + id).principal(USER))
                .andExpect(status().isNoContent());
    }

    @Test
    void otherUsersGoalReturns404() throws Exception {

        String created = mockMvc.perform(post(BASE).principal(OTHER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(tomorrow, "FLASHCARD", 60)))
                .andReturn().getResponse().getContentAsString();

        String id = created.replaceAll(".*\"id\":(\\d+).*", "$1");

        mockMvc.perform(delete(BASE + "/" + id).principal(USER))
                .andExpect(status().isNotFound());

        mockMvc.perform(put(BASE + "/" + id).principal(USER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetSeconds\":1,\"targetCount\":0,\"repeatInDay\":false}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidTimezoneReturns400() throws Exception {

        mockMvc.perform(get(BASE).principal(USER)
                        .param("date", tomorrow.toString())
                        .param("tz", "Not/AZone"))
                .andExpect(status().isBadRequest());
    }
}
