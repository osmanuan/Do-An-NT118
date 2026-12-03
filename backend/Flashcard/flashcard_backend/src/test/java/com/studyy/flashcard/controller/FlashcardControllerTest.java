package com.studyy.flashcard.controller;

import com.studyy.flashcard.exception.GlobalExceptionHandler;
import com.studyy.flashcard.repository.FlashcardSetRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

import java.nio.charset.StandardCharsets;
import java.security.Principal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class FlashcardControllerTest {

    private static final String BASE = "/api/v1/flashcards";
    private static final Principal USER = new UsernamePasswordAuthenticationToken("9101", null);
    private static final Principal OTHER = new UsernamePasswordAuthenticationToken("9102", null);

    @Autowired
    private FlashcardController controller;

    @Autowired
    private GlobalExceptionHandler advice;

    @Autowired
    private FlashcardSetRepository sets;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        sets.deleteAll();
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(advice)
                .build();
    }

    private static final String SET_JSON = """
            {"name":"Tu vung","description":"mo ta","visibility":"PUBLIC",
             "cards":[{"term":"apple","definition":"qua tao"},
                      {"term":"dog","definition":"con cho"}]}
            """;

    private long createSet(Principal who) throws Exception {
        MvcResult result = mockMvc.perform(post(BASE + "/sets").principal(who)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(SET_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.cardCount").value(2))
                .andReturn();
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.data.id"))
                .longValue();
    }

    @Test
    void createReturns201WithEnvelope() throws Exception {
        createSet(USER);
    }

    @Test
    void blankNameReturns400() throws Exception {

        mockMvc.perform(post(BASE + "/sets").principal(USER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\" \",\"cards\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void getOthersPrivateSetReturns404() throws Exception {

        long id = createSet(USER);
        sets.findById(id).orElseThrow().setVisibility(
                com.studyy.flashcard.enums.FlashcardVisibility.PRIVATE);
        sets.flush();

        mockMvc.perform(get(BASE + "/sets/" + id).principal(OTHER))
                .andExpect(status().isNotFound());
        mockMvc.perform(get(BASE + "/sets/" + id).principal(USER))
                .andExpect(status().isOk());
    }

    @Test
    void listSupportsQueryAndPaging() throws Exception {

        createSet(USER);

        mockMvc.perform(get(BASE + "/sets").principal(OTHER)
                        .param("q", "tu").param("scope", "all")
                        .param("sort", "newest").param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.items[0].owner").value(false));

        mockMvc.perform(get(BASE + "/sets").principal(OTHER).param("scope", "mine"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(0));

        mockMvc.perform(get(BASE + "/sets").principal(OTHER).param("size", "999"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deleteReturns204AndOtherUserGets404() throws Exception {

        long id = createSet(USER);

        mockMvc.perform(delete(BASE + "/sets/" + id).principal(OTHER))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete(BASE + "/sets/" + id).principal(USER))
                .andExpect(status().isNoContent());
    }

    @Test
    void importAcceptsRawBodyWithFilename() throws Exception {

        mockMvc.perform(post(BASE + "/sets/import").principal(USER)
                        .param("filename", "bo.txt").param("name", "Nhap")
                        .contentType("text/plain")
                        .content("a - 1\nb - 2\nc - 3".getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.name").value("Nhap"))
                .andExpect(jsonPath("$.data.cardCount").value(3));

        mockMvc.perform(post(BASE + "/sets/import").principal(USER)
                        .param("filename", "bo.pdf")
                        .contentType("application/octet-stream")
                        .content(new byte[]{1, 2, 3}))
                .andExpect(status().isBadRequest());
    }

    @Test
    void resultAndStatsRoundTrip() throws Exception {

        long id = createSet(USER);
        MvcResult detail = mockMvc.perform(get(BASE + "/sets/" + id).principal(USER)).andReturn();
        long first = ((Number) JsonPath.read(detail.getResponse().getContentAsString(),
                "$.data.cards[0].id")).longValue();

        mockMvc.perform(post(BASE + "/sets/" + id + "/results").principal(USER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"masteredCardIds\":[" + first + "],\"reviewCardIds\":[],"
                                + "\"durationSeconds\":90}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.mastered").value(1));

        mockMvc.perform(get(BASE + "/sets/" + id + "/stats").principal(USER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.attempts").value(1))
                .andExpect(jsonPath("$.data.totalDurationSeconds").value(90))
                .andExpect(jsonPath("$.data.masteredCards").value(1));
    }

    @Test
    void foldersCrud() throws Exception {

        MvcResult created = mockMvc.perform(post(BASE + "/folders").principal(USER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Hoc ky 1\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long id = ((Number) JsonPath.read(created.getResponse().getContentAsString(),
                "$.data.id")).longValue();

        mockMvc.perform(put(BASE + "/folders/" + id).principal(USER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Moi\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Moi"));

        mockMvc.perform(get(BASE + "/folders").principal(USER))
                .andExpect(jsonPath("$.data.length()").value(1));

        mockMvc.perform(delete(BASE + "/folders/" + id).principal(OTHER))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete(BASE + "/folders/" + id).principal(USER))
                .andExpect(status().isNoContent());
    }

    private long firstCardId(long setId, Principal who) throws Exception {
        MvcResult result = mockMvc.perform(get(BASE + "/sets/" + setId).principal(who))
                .andExpect(status().isOk())
                .andReturn();
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(),
                "$.data.cards[0].id")).longValue();
    }

    @Test
    void imageEndpointsRoundTrip() throws Exception {

        long cardId = firstCardId(createSet(USER), USER);
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3};
        String url = BASE + "/cards/" + cardId + "/images/front";

        mockMvc.perform(put(url).principal(USER)
                        .contentType(MediaType.IMAGE_PNG).content(png))
                .andExpect(status().isNoContent());

        MvcResult fetched = mockMvc.perform(get(url).principal(USER))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .header().string("X-Content-Type-Options", "nosniff"))
                .andReturn();
        org.junit.jupiter.api.Assertions.assertEquals(
                "image/png", fetched.getResponse().getContentType());
        org.junit.jupiter.api.Assertions.assertArrayEquals(
                png, fetched.getResponse().getContentAsByteArray());

        mockMvc.perform(delete(url).principal(OTHER))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete(url).principal(USER))
                .andExpect(status().isNoContent());
        mockMvc.perform(get(url).principal(USER))
                .andExpect(status().isNotFound());
    }

    @Test
    void imageRejectsBadSideAndNonImage() throws Exception {

        long cardId = firstCardId(createSet(USER), USER);

        mockMvc.perform(put(BASE + "/cards/" + cardId + "/images/middle").principal(USER)
                        .content(new byte[]{1, 2, 3}))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put(BASE + "/cards/" + cardId + "/images/back").principal(USER)
                        .content("<svg/>".getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isBadRequest());
    }
}
