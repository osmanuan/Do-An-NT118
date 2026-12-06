package com.studyy.group.controller;

import com.studyy.group.exception.GlobalExceptionHandler;

import com.jayway.jsonpath.JsonPath;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.security.Principal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class GroupControllerTest {

    private static final Principal OWNER = new UsernamePasswordAuthenticationToken("1", null);
    private static final Principal BOB = new UsernamePasswordAuthenticationToken("2", null);
    private static final Principal EVE = new UsernamePasswordAuthenticationToken("3", null);

    @Autowired
    private GroupController controller;

    @Autowired
    private GlobalExceptionHandler advice;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(controller).setControllerAdvice(advice).build();
    }

    private String json(Principal who, String path, String body) throws Exception {
        return mvc.perform(post(path).principal(who)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andReturn().getResponse().getContentAsString();
    }

    private long createGroup(String name, String password) throws Exception {
        String pw = password == null ? "" : ",\"password\":\"" + password + "\"";
        String res = json(OWNER, "/api/v1/groups",
                "{\"name\":\"" + name + "\",\"maxMembers\":3,\"displayName\":\"An\"" + pw + "}");
        return ((Number) JsonPath.read(res, "$.data.id")).longValue();
    }

    @Test
    void createReturnsCodeToOwnerAndListsAsMine() throws Exception {
        long id = createGroup("Nhom A", null);

        mvc.perform(get("/api/v1/groups/" + id).principal(OWNER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.joined").value(true))
                .andExpect(jsonPath("$.data.role").value("OWNER"))
                .andExpect(jsonPath("$.data.code").isNotEmpty())
                .andExpect(jsonPath("$.data.memberCount").value(1));

        mvc.perform(get("/api/v1/groups?mine=true").principal(OWNER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.id==" + id + ")]").isNotEmpty());

        // Nguoi ngoai khong thay ma moi.
        mvc.perform(get("/api/v1/groups/" + id).principal(BOB))
                .andExpect(jsonPath("$.data.joined").value(false))
                .andExpect(jsonPath("$.data.code").doesNotExist());
    }

    @Test
    void maxMembersIsCappedAtFifty() throws Exception {
        String base = "{\"name\":\"Nhom lon\",\"displayName\":\"An\",\"maxMembers\":";
        mvc.perform(post("/api/v1/groups").principal(OWNER)
                        .contentType(MediaType.APPLICATION_JSON).content(base + "51}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/groups").principal(OWNER)
                        .contentType(MediaType.APPLICATION_JSON).content(base + "50}"))
                .andExpect(status().isCreated());
    }

    @Test
    void joinByCodeWorksAndFullGroupIsRejected() throws Exception {
        long id = createGroup("Nhom B", null);
        String code = JsonPath.read(
                mvc.perform(get("/api/v1/groups/" + id).principal(OWNER))
                        .andReturn().getResponse().getContentAsString(), "$.data.code");

        mvc.perform(post("/api/v1/groups/join-by-code").principal(BOB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"" + code.toLowerCase() + "\",\"displayName\":\"Bob\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.joined").value(true))
                .andExpect(jsonPath("$.data.memberCount").value(2));

        json(EVE, "/api/v1/groups/" + id + "/join", "{}");
        mvc.perform(post("/api/v1/groups/" + id + "/join").principal(
                        new UsernamePasswordAuthenticationToken("4", null))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isConflict());

        mvc.perform(post("/api/v1/groups/join-by-code").principal(BOB)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"ZZZZZZ\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void wrongPasswordIsForbidden() throws Exception {
        long id = createGroup("Nhom C", "bi-mat");

        mvc.perform(post("/api/v1/groups/" + id + "/join").principal(BOB)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"password\":\"sai\"}"))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/v1/groups/" + id + "/join").principal(BOB)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"password\":\"bi-mat\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void messagesRequireMembershipAndSupportPolling() throws Exception {
        long id = createGroup("Nhom D", null);

        mvc.perform(get("/api/v1/groups/" + id + "/messages").principal(BOB))
                .andExpect(status().isForbidden());

        String first = json(OWNER, "/api/v1/groups/" + id + "/messages", "{\"content\":\"xin chao\"}");
        long firstId = ((Number) JsonPath.read(first, "$.data.id")).longValue();
        json(OWNER, "/api/v1/groups/" + id + "/messages", "{\"content\":\"tin hai\"}");

        mvc.perform(get("/api/v1/groups/" + id + "/messages").principal(OWNER))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].content").value("xin chao"))
                .andExpect(jsonPath("$.data[0].mine").value(true));

        mvc.perform(get("/api/v1/groups/" + id + "/messages?after=" + firstId).principal(OWNER))
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].content").value("tin hai"));

        mvc.perform(post("/api/v1/groups/" + id + "/messages").principal(OWNER)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"  \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void ownMessageCanBeRecalledAndOthersCannotRecallIt() throws Exception {
        long id = createGroup("Nhom R", null);
        json(BOB, "/api/v1/groups/" + id + "/join", "{\"displayName\":\"Bob\"}");

        String sent = json(OWNER, "/api/v1/groups/" + id + "/messages", "{\"content\":\"bi mat\"}");
        long mid = ((Number) JsonPath.read(sent, "$.data.id")).longValue();

        // Nguoi khac khong thu hoi duoc.
        mvc.perform(delete("/api/v1/groups/" + id + "/messages/" + mid).principal(BOB))
                .andExpect(status().isForbidden());

        mvc.perform(delete("/api/v1/groups/" + id + "/messages/" + mid).principal(OWNER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.deleted").value(true))
                .andExpect(jsonPath("$.data.content").value(""));

        // Tin van con trong danh sach nhung da thu hoi, may khac cung thay.
        mvc.perform(get("/api/v1/groups/" + id + "/messages").principal(BOB))
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].deleted").value(true))
                .andExpect(jsonPath("$.data[0].content").value(""));

        // Nguoi ngoai nhom khong thu hoi duoc, tin khong ton tai thi 404.
        mvc.perform(delete("/api/v1/groups/" + id + "/messages/" + mid).principal(EVE))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/v1/groups/" + id + "/messages/99999").principal(OWNER))
                .andExpect(status().isNotFound());
    }

    @Test
    void fileCanBeSentDownloadedByMembersAndGoneAfterRecall() throws Exception {
        long id = createGroup("Nhom F", null);
        json(BOB, "/api/v1/groups/" + id + "/join", "{\"displayName\":\"Bob\"}");

        byte[] data = {1, 2, 3, 4, 5};
        String res = mvc.perform(post("/api/v1/groups/" + id + "/messages/files").param("filename", "bai tap.pdf").param("caption", "xem nhe")
                        .principal(OWNER).contentType("application/pdf").content(data))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.attachmentName").value("bai tap.pdf"))
                .andExpect(jsonPath("$.data.attachmentSize").value(5))
                .andExpect(jsonPath("$.data.content").value("xem nhe"))
                .andReturn().getResponse().getContentAsString();
        long mid = ((Number) JsonPath.read(res, "$.data.id")).longValue();

        byte[] got = mvc.perform(get("/api/v1/groups/" + id + "/messages/" + mid + "/file").principal(BOB))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        org.junit.jupiter.api.Assertions.assertArrayEquals(data, got);

        // Nguoi ngoai nhom khong tai duoc.
        mvc.perform(get("/api/v1/groups/" + id + "/messages/" + mid + "/file").principal(EVE))
                .andExpect(status().isForbidden());

        mvc.perform(delete("/api/v1/groups/" + id + "/messages/" + mid).principal(OWNER))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/groups/" + id + "/messages/" + mid + "/file").principal(BOB))
                .andExpect(status().isNotFound());
    }

    @Test
    void downloadIsAttachmentWithNosniffAndNotReachableThroughAnotherGroup() throws Exception {
        long id = createGroup("Nhom T", null);
        long other = createGroup("Nhom U", null);

        String html = mvc.perform(post("/api/v1/groups/" + id + "/messages/files")
                        .param("filename", "trang.html").principal(OWNER)
                        .contentType("text/html").content("<script>x</script>".getBytes()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.attachmentType").value("application/octet-stream"))
                .andReturn().getResponse().getContentAsString();
        long mid = ((Number) JsonPath.read(html, "$.data.id")).longValue();

        mvc.perform(get("/api/v1/groups/" + id + "/messages/" + mid + "/file").principal(OWNER))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Content-Disposition", startsWith("attachment")));

        // Tin cua nhom nay khong tai/thu hoi duoc qua duong dan cua nhom khac.
        mvc.perform(get("/api/v1/groups/" + other + "/messages/" + mid + "/file").principal(OWNER))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/v1/groups/" + other + "/messages/" + mid).principal(OWNER))
                .andExpect(status().isNotFound());
    }

    @Test
    void deletingGroupThatHasFilesSucceeds() throws Exception {
        long id = createGroup("Nhom X", null);
        mvc.perform(post("/api/v1/groups/" + id + "/messages/files")
                        .param("filename", "a.png").principal(OWNER)
                        .contentType("image/png").content(new byte[]{1, 2, 3}))
                .andExpect(status().isCreated());

        mvc.perform(delete("/api/v1/groups/" + id).principal(OWNER))
                .andExpect(status().isOk());
    }

    @Test
    void outsiderIsRejectedBeforeBodyIsRead() throws Exception {
        long id = createGroup("Nhom Y", null);
        mvc.perform(post("/api/v1/groups/" + id + "/messages/files")
                        .param("filename", "a.bin").principal(EVE)
                        .contentType("application/octet-stream").content(new byte[]{1}))
                .andExpect(status().isForbidden());
    }

    @Test
    void fileValidationRejectsEmptyOversizedAndNonMembers() throws Exception {
        long id = createGroup("Nhom V", null);

        mvc.perform(post("/api/v1/groups/" + id + "/messages/files").param("filename", "a.txt")
                        .principal(OWNER).contentType("text/plain").content(new byte[0]))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/api/v1/groups/" + id + "/messages/files").param("filename", "a.bin")
                        .principal(OWNER).contentType("application/octet-stream")
                        .content(new byte[5 * 1024 * 1024 + 1]))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/api/v1/groups/" + id + "/messages/files").param("filename", "a.txt")
                        .principal(BOB).contentType("text/plain").content(new byte[]{1}))
                .andExpect(status().isForbidden());

        // Ten tep co duong dan chi giu phan cuoi.
        mvc.perform(post("/api/v1/groups/" + id + "/messages/files").param("filename", "../../etc/passwd")
                        .principal(OWNER).contentType("text/plain").content(new byte[]{1}))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.attachmentName").value("passwd"));
    }

    @Test
    void ownerCanBlockAndBlockedUserCannotRejoin() throws Exception {
        long id = createGroup("Nhom E", null);
        json(BOB, "/api/v1/groups/" + id + "/join", "{\"displayName\":\"Bob\"}");

        // Thanh vien thuong khong duoc chan.
        mvc.perform(post("/api/v1/groups/" + id + "/blocks").principal(BOB)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"userId\":1}"))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/v1/groups/" + id + "/blocks").principal(OWNER)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"userId\":2}"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/groups/" + id + "/blocks").principal(OWNER))
                .andExpect(jsonPath("$.data[0].userName").value("Bob"));

        mvc.perform(post("/api/v1/groups/" + id + "/join").principal(BOB)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());

        mvc.perform(delete("/api/v1/groups/" + id + "/blocks/2").principal(OWNER))
                .andExpect(status().isOk());
        mvc.perform(post("/api/v1/groups/" + id + "/join").principal(BOB)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
    }

    @Test
    void ownerLeavingPassesOwnershipAndLastLeaveDeletesGroup() throws Exception {
        long id = createGroup("Nhom F", null);
        json(BOB, "/api/v1/groups/" + id + "/join", "{\"displayName\":\"Bob\"}");

        mvc.perform(post("/api/v1/groups/" + id + "/leave").principal(OWNER))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/groups/" + id).principal(BOB))
                .andExpect(jsonPath("$.data.role").value("OWNER"));

        mvc.perform(post("/api/v1/groups/" + id + "/leave").principal(BOB))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/groups/" + id).principal(BOB))
                .andExpect(status().isNotFound());
    }
}
