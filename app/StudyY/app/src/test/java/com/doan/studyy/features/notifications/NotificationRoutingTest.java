package com.doan.studyy.features.notifications;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.app.Application;
import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.R;
import com.doan.studyy.StudyYApplication;
import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.core.network.ApiException;
import com.doan.studyy.core.network.TokenStore;
import com.doan.studyy.data.local.db.StudyYDb;
import com.doan.studyy.data.model.AuthSession;
import com.doan.studyy.data.model.TestSummaryRemote;
import com.doan.studyy.features.calendar.tracking.EventFireBaseMessagingService;
import com.doan.studyy.features.flashcard.tracking.FlashcardFireBaseMessagingService;
import com.doan.studyy.features.notifications.tracking.FireBaseMessagingService;
import com.doan.studyy.features.notifications.tracking.NotificationRouter;
import com.doan.studyy.features.notifications.tracking.NotificationRouter.RouteSpec;
import com.doan.studyy.features.test.TestDbTestSupport;
import com.doan.studyy.features.test.data.TestRepository;
import com.doan.studyy.features.test.data.TestTakingRepository;
import com.doan.studyy.features.test.data.model.Question;
import com.doan.studyy.features.test.tracking.TestFireBaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.File;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.xml.parsers.DocumentBuilderFactory;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

/**
 * Black-box acceptance and regression tests for:
 * <ul>
 *   <li>Shared FCM routing &amp; channel mapping ({@link NotificationRouter})</li>
 *   <li>Feature service delegation ({@link FlashcardFireBaseMessagingService},
 *       {@link TestFireBaseMessagingService}, {@link EventFireBaseMessagingService},
 *       {@link FireBaseMessagingService})</li>
 *   <li>Safe raw extra normalization and consumed-key cleanup</li>
 *   <li>Manifest metadata &amp; {@code singleTop} launchMode configuration</li>
 *   <li>{@link TestTakingRepository#loadSession} deep-link server attempt hydration</li>
 * </ul>
 */
public class NotificationRoutingTest {

    private static final String ANDROID_NS = "http://schemas.android.com/apk/res/android";

    private TestDbTestSupport.FkEnforcingTestDao fakeDao;
    private Application stubApp;

    @Before
    public void setUp() throws Exception {
        TestDbTestSupport.installSyncArchExecutor();
        fakeDao = new TestDbTestSupport.FkEnforcingTestDao();
        TestDbTestSupport.installStubDb(fakeDao);
        stubApp = TestDbTestSupport.createStubApplication();
    }

    @After
    public void tearDown() throws Exception {
        ApiClient.clearForTest();
        TestDbTestSupport.clearStubDb();
        TestDbTestSupport.clearSyncArchExecutor();
    }

    // ------------------------------------------------------------------ 1-2. Flashcard routing

    @Test
    public void flashcardWithDataAndNotificationPayloadsAndValidSetIdRoutesToStudyScreen() {
        Map<String, String> data = mapOf(
                "type", "flashcard",
                "setId", "42"
        );
        RouteSpec spec = NotificationRouter.resolve(
                "Ôn tập bộ thẻ Từ vựng IELTS",
                "Bạn còn 12 thẻ cần ôn hôm nay.",
                data
        );

        assertNotNull(spec);
        assertEquals(NotificationRouter.TYPE_FLASHCARD, spec.getType());
        assertEquals(StudyYApplication.CHANNEL_ID_FLASHCARD, spec.getChannelId());
        assertEquals("flashcard", spec.getChannelId());
        assertEquals(R.id.cl_flashcard_card_base_root, spec.getDestinationId());
        assertEquals(42L, spec.getFlashcardSetId());
        assertEquals(0L, spec.getTestId());
        assertEquals(0L, spec.getAttemptId());
        assertEquals("Ôn tập bộ thẻ Từ vựng IELTS", spec.getTitle());
        assertEquals("Bạn còn 12 thẻ cần ôn hôm nay.", spec.getContentText());
        assertEquals("Bạn còn 12 thẻ cần ôn hôm nay.", spec.getBigText());
    }

    @Test
    public void flashcardWithDataOnlyPayloadAndAliasesRoutesCorrectly() {
        // flashcardSetId alias
        RouteSpec byAlias1 = NotificationRouter.resolve(
                null,
                null,
                mapOf(
                        "type", "flashcard",
                        "flashcardSetId", "77",
                        "title", "Flashcard Data Title",
                        "body", "Flashcard Data Body"
                )
        );
        assertNotNull(byAlias1);
        assertEquals("flashcard", byAlias1.getChannelId());
        assertEquals(R.id.cl_flashcard_card_base_root, byAlias1.getDestinationId());
        assertEquals(77L, byAlias1.getFlashcardSetId());
        assertEquals("Flashcard Data Title", byAlias1.getTitle());
        assertEquals("Flashcard Data Body", byAlias1.getContentText());

        // id alias
        RouteSpec byAlias2 = NotificationRouter.resolve(
                "Title",
                "Body",
                mapOf("type", "flashcard", "id", "88")
        );
        assertNotNull(byAlias2);
        assertEquals(R.id.cl_flashcard_card_base_root, byAlias2.getDestinationId());
        assertEquals(88L, byAlias2.getFlashcardSetId());
    }

    @Test
    public void flashcardWithoutIdOrWithInvalidIdRoutesToFlashcardsListScreen() {
        List<Map<String, String>> listCases = Arrays.asList(
                mapOf("type", "flashcard"),
                mapOf("type", "flashcard", "setId", ""),
                mapOf("type", "flashcard", "setId", "   "),
                mapOf("type", "flashcard", "setId", "0"),
                mapOf("type", "flashcard", "setId", "-5"),
                mapOf("type", "flashcard", "setId", "abc"),
                mapOf("type", "flashcard", "flashcardSetId", "0", "id", "-1")
        );

        for (Map<String, String> data : listCases) {
            RouteSpec spec = NotificationRouter.resolve("Nhắc Flashcard", "Mở danh sách thẻ", data);
            assertNotNull("Expected RouteSpec for " + data, spec);
            assertEquals("flashcard", spec.getChannelId());
            assertEquals(R.id.cl_flashcard_base_root, spec.getDestinationId());
            assertEquals(0L, spec.getFlashcardSetId());
        }
    }

    // ------------------------------------------------------------------ 3-4. Test routing

    @Test
    public void testWithDataAndNotificationPayloadsAndValidTestIdRoutesToTestTakingScreen() {
        // Without attemptId -> attemptId == 0L
        RouteSpec withoutAttempt = NotificationRouter.resolve(
                "Đề thi mới: Toán rời rạc",
                "Nhấn để bắt đầu làm bài ngay.",
                mapOf("type", "test", "testId", "15")
        );
        assertNotNull(withoutAttempt);
        assertEquals(NotificationRouter.TYPE_TEST, withoutAttempt.getType());
        assertEquals(StudyYApplication.CHANNEL_ID_TEST, withoutAttempt.getChannelId());
        assertEquals("test", withoutAttempt.getChannelId());
        assertEquals(R.id.cl_test_taking_root, withoutAttempt.getDestinationId());
        assertEquals(15L, withoutAttempt.getTestId());
        assertEquals(0L, withoutAttempt.getAttemptId());
        assertEquals("Đề thi mới: Toán rời rạc", withoutAttempt.getTitle());
        assertEquals("Nhấn để bắt đầu làm bài ngay.", withoutAttempt.getContentText());

        // With positive attemptId -> attemptId preserved
        RouteSpec withAttempt = NotificationRouter.resolve(
                "Tiếp tục bài làm",
                "Bạn còn thời gian làm bài.",
                mapOf("type", "test", "testId", "15", "attemptId", "108")
        );
        assertNotNull(withAttempt);
        assertEquals("test", withAttempt.getChannelId());
        assertEquals(R.id.cl_test_taking_root, withAttempt.getDestinationId());
        assertEquals(15L, withAttempt.getTestId());
        assertEquals(108L, withAttempt.getAttemptId());

        // With "id" alias
        RouteSpec byIdAlias = NotificationRouter.resolve(
                "Test Title",
                "Test Body",
                mapOf("type", "test", "id", "29")
        );
        assertNotNull(byIdAlias);
        assertEquals(R.id.cl_test_taking_root, byIdAlias.getDestinationId());
        assertEquals(29L, byIdAlias.getTestId());
    }

    @Test
    public void testWithoutIdOrWithInvalidIdRoutesToTestsExploreScreen() {
        List<Map<String, String>> exploreCases = Arrays.asList(
                mapOf("type", "test"),
                mapOf("type", "test", "testId", ""),
                mapOf("type", "test", "testId", "0"),
                mapOf("type", "test", "testId", "-5"),
                mapOf("type", "test", "testId", "abc"),
                mapOf("type", "test", "testId", "0", "attemptId", "99")
        );

        for (Map<String, String> data : exploreCases) {
            RouteSpec spec = NotificationRouter.resolve("Nhắc luyện đề", "Khám phá đề thi", data);
            assertNotNull("Expected RouteSpec for " + data, spec);
            assertEquals("test", spec.getChannelId());
            assertEquals(R.id.cl_test_explore_root, spec.getDestinationId());
            assertEquals(0L, spec.getTestId());
            assertEquals(0L, spec.getAttemptId());
        }
    }

    // ------------------------------------------------------------------ 5-7. Event routing

    @Test
    public void eventWithTitleTimeDescriptionAndScreenHomeDisplaysAllFieldsAndRoutesHome() {
        Map<String, String> data = mapOf(
                "type", "event",
                "title", "Ôn tập Chương 3 Mạng máy tính",
                "time", "09:00 - 10:30",
                "description", "Làm 20 câu trắc nghiệm + tổng kết flashcard",
                "screen", "home"
        );
        RouteSpec spec = NotificationRouter.resolve(null, null, data);

        assertNotNull(spec);
        assertEquals(NotificationRouter.TYPE_EVENT, spec.getType());
        assertEquals(StudyYApplication.CHANNEL_ID_EVENT, spec.getChannelId());
        assertEquals("event", spec.getChannelId());
        assertEquals("Ôn tập Chương 3 Mạng máy tính", spec.getTitle());
        assertTrue(
                "contentText must contain event time",
                spec.getContentText().contains("09:00 - 10:30")
        );
        assertTrue(
                "contentText must contain event description",
                spec.getContentText().contains("Làm 20 câu trắc nghiệm + tổng kết flashcard")
        );
        assertTrue(
                "bigText must contain event time",
                spec.getBigText().contains("09:00 - 10:30")
        );
        assertTrue(
                "bigText must contain event description",
                spec.getBigText().contains("Làm 20 câu trắc nghiệm + tổng kết flashcard")
        );
        assertEquals(R.id.cl_home_root, spec.getDestinationId());
        assertEquals(NotificationRouter.HOME_SCREEN_HOME, spec.getHomeScreenType());
    }

    @Test
    public void eventScreenVariantsRouteToHomeOrViewAllSafely() {
        List<String> viewAllScreens = Arrays.asList(
                "home_view_all",
                "view_all",
                "all",
                "cl_home_view_all_root",
                "HOME_VIEW_ALL"
        );
        for (String screen : viewAllScreens) {
            RouteSpec spec = NotificationRouter.resolve(
                    "Lịch học",
                    "Chi tiết",
                    mapOf("type", "event", "screen", screen)
            );
            assertNotNull(spec);
            assertEquals("event", spec.getChannelId());
            assertEquals(
                    "Screen '" + screen + "' must route to cl_home_view_all_root",
                    R.id.cl_home_view_all_root,
                    spec.getDestinationId()
            );
            assertEquals(NotificationRouter.HOME_SCREEN_VIEW_ALL, spec.getHomeScreenType());
        }

        // Alias keys screenType / targetScreen
        RouteSpec byScreenType = NotificationRouter.resolve(
                "Event",
                "Desc",
                mapOf("type", "schedule", "screenType", "home_view_all")
        );
        assertNotNull(byScreenType);
        assertEquals("event", byScreenType.getChannelId());
        assertEquals(R.id.cl_home_view_all_root, byScreenType.getDestinationId());

        RouteSpec byTargetScreen = NotificationRouter.resolve(
                "Event",
                "Desc",
                mapOf("type", "event", "targetScreen", "view_all")
        );
        assertNotNull(byTargetScreen);
        assertEquals(R.id.cl_home_view_all_root, byTargetScreen.getDestinationId());

        // Unknown / blank screen defaults safely to cl_home_root
        RouteSpec unknownScreen = NotificationRouter.resolve(
                "Event",
                "Desc",
                mapOf("type", "event", "screen", "unknown_target")
        );
        assertNotNull(unknownScreen);
        assertEquals(R.id.cl_home_root, unknownScreen.getDestinationId());
        assertEquals(NotificationRouter.HOME_SCREEN_HOME, unknownScreen.getHomeScreenType());
    }

    @Test
    public void eventFallsBackToNotificationTitleAndBodyWhenDataOmitsTitleOrDescription() {
        // data omits title and description, provides time; notification provides title and body
        RouteSpec withTimeAndNotifFallback = NotificationRouter.resolve(
                "Nhắc lịch học từ notification",
                "Phòng học nhóm B204",
                mapOf("type", "event", "time", "19:30", "screen", "home")
        );
        assertNotNull(withTimeAndNotifFallback);
        assertEquals("event", withTimeAndNotifFallback.getChannelId());
        assertEquals("Nhắc lịch học từ notification", withTimeAndNotifFallback.getTitle());
        assertTrue(withTimeAndNotifFallback.getContentText().contains("19:30"));
        assertTrue(withTimeAndNotifFallback.getContentText().contains("Phòng học nhóm B204"));
        assertTrue(withTimeAndNotifFallback.getBigText().contains("19:30"));
        assertTrue(withTimeAndNotifFallback.getBigText().contains("Phòng học nhóm B204"));

        // data omits title, time, and description completely; notification supplies both
        RouteSpec fullNotifFallback = NotificationRouter.resolve(
                "Sự kiện hôm nay",
                "20:00 • Ôn thi cuối kỳ",
                mapOf("type", "event", "screen", "home_view_all")
        );
        assertNotNull(fullNotifFallback);
        assertEquals("Sự kiện hôm nay", fullNotifFallback.getTitle());
        assertEquals("20:00 • Ôn thi cuối kỳ", fullNotifFallback.getContentText());
        assertEquals("20:00 • Ôn thi cuối kỳ", fullNotifFallback.getBigText());
        assertEquals(R.id.cl_home_view_all_root, fullNotifFallback.getDestinationId());
    }

    // ------------------------------------------------------------------ 8. Unknown / missing type

    @Test
    public void missingOrUnknownTypeReturnsNullSafelyWithoutThrowing() {
        assertNull(NotificationRouter.resolve("Title", "Body", null));
        assertNull(NotificationRouter.resolve("Title", "Body", Collections.emptyMap()));
        assertNull(NotificationRouter.resolve("Title", "Body", mapOf("type", "")));
        assertNull(NotificationRouter.resolve("Title", "Body", mapOf("type", "   ")));
        assertNull(NotificationRouter.resolve("Title", "Body", mapOf("type", "unknown_feature")));
        assertNull(NotificationRouter.resolve(null, null, mapOf("setId", "42")));
    }

    @Test
    public void typeMatchingIsTrimmedAndCaseInsensitive() {
        RouteSpec flashcard = NotificationRouter.resolve("T", "B", mapOf("type", "  FLASHCARD ", "setId", "3"));
        assertNotNull(flashcard);
        assertEquals("flashcard", flashcard.getChannelId());
        assertEquals(R.id.cl_flashcard_card_base_root, flashcard.getDestinationId());

        RouteSpec test = NotificationRouter.resolve("T", "B", mapOf("type", "Test", "testId", "9"));
        assertNotNull(test);
        assertEquals("test", test.getChannelId());
        assertEquals(R.id.cl_test_taking_root, test.getDestinationId());

        RouteSpec event = NotificationRouter.resolve("T", "B", mapOf("type", " EVENT "));
        assertNotNull(event);
        assertEquals("event", event.getChannelId());
        assertEquals(R.id.cl_home_root, event.getDestinationId());
    }

    // ------------------------------------------------------------------ 9. Feature delegation

    @Test
    public void featureMessagingServicesDelegateConsistentlyThroughSharedRouterContract()
            throws Exception {
        Map<String, String> flashData = mapOf("type", "flashcard", "setId", "42");
        RouteSpec routerFlash = NotificationRouter.resolve("FC Title", "FC Body", flashData);
        RouteSpec serviceFlash = FlashcardFireBaseMessagingService.buildRouteSpec("FC Title", "FC Body", flashData);
        assertEquals(routerFlash, serviceFlash);

        Map<String, String> testData = mapOf("type", "test", "testId", "15", "attemptId", "7");
        RouteSpec routerTest = NotificationRouter.resolve("T Title", "T Body", testData);
        RouteSpec serviceTest = TestFireBaseMessagingService.buildRouteSpec("T Title", "T Body", testData);
        assertEquals(routerTest, serviceTest);

        Map<String, String> eventData = mapOf(
                "type", "event",
                "title", "Họp nhóm",
                "time", "14:00",
                "description", "Review sprint",
                "screen", "home_view_all"
        );
        RouteSpec routerEvent = NotificationRouter.resolve("E Title", "E Body", eventData);
        RouteSpec serviceEvent = EventFireBaseMessagingService.buildRouteSpec("E Title", "E Body", eventData);
        assertEquals(routerEvent, serviceEvent);

        // Verify shared handler entry points and feature service overrides exist
        Method handleRemote = FireBaseMessagingService.class.getMethod(
                "handleRemoteMessage", Context.class, RemoteMessage.class);
        assertNotNull(handleRemote);
        Method dispatch = FireBaseMessagingService.class.getMethod(
                "dispatchNotification", Context.class, String.class, String.class, Map.class);
        assertNotNull(dispatch);

        assertNotNull(FlashcardFireBaseMessagingService.class.getMethod("onMessageReceived", RemoteMessage.class));
        assertNotNull(TestFireBaseMessagingService.class.getMethod("onMessageReceived", RemoteMessage.class));
        assertNotNull(EventFireBaseMessagingService.class.getMethod("onMessageReceived", RemoteMessage.class));
    }

    // ------------------------------------------------------------------ 10. Safe extras & manifest

    @Test
    public void normalizeRawExtrasHandlesNonStringValuesSafelyAndConsumedKeysCoverAllExtras() {
        Map<String, Object> raw = new LinkedHashMap<>();
        raw.put("google.sent_time", 1_765_000_000_000L);
        raw.put("google.ttl", 2_419_200);
        raw.put("arbitrary_object", new Object());
        raw.put("boolean_flag", Boolean.TRUE);
        raw.put("null_value", null);
        raw.put(null, "ignored");
        raw.put(NotificationRouter.EXTRA_NOTIF_TYPE, "test");
        raw.put(NotificationRouter.EXTRA_TEST_ID, 15L);
        raw.put("attemptId", 108);
        raw.put("screen", "home_view_all");
        raw.put("title", "Thông báo");

        Map<String, String> normalized = NotificationRouter.normalizeRawExtras(raw);
        assertEquals("test", normalized.get(NotificationRouter.EXTRA_NOTIF_TYPE));
        assertEquals("15", normalized.get(NotificationRouter.EXTRA_TEST_ID));
        assertEquals("108", normalized.get("attemptId"));
        assertEquals("home_view_all", normalized.get("screen"));
        assertEquals("Thông báo", normalized.get("title"));
        // Non-String/Number values are ignored without ClassCastException
        assertFalse(normalized.containsKey("arbitrary_object"));
        assertFalse(normalized.containsKey("boolean_flag"));
        assertFalse(normalized.containsKey("null_value"));

        // Normalized map resolves cleanly through NotificationRouter
        RouteSpec resolved = NotificationRouter.resolve(null, null, normalized);
        assertNotNull(resolved);
        assertEquals("test", resolved.getChannelId());
        assertEquals(R.id.cl_test_taking_root, resolved.getDestinationId());
        assertEquals(15L, resolved.getTestId());
        assertEquals(108L, resolved.getAttemptId());

        // Null / empty input is safe
        assertTrue(NotificationRouter.normalizeRawExtras(null).isEmpty());
        assertTrue(NotificationRouter.normalizeRawExtras(Collections.emptyMap()).isEmpty());

        // CONSUMED_INTENT_KEYS must cover all EXTRA_NOTIF_* and raw FCM keys
        Set<String> expectedConsumed = new HashSet<>(Arrays.asList(
                NotificationRouter.EXTRA_NOTIF_TYPE,
                NotificationRouter.EXTRA_FLASHCARD_SET_ID,
                NotificationRouter.EXTRA_TEST_ID,
                NotificationRouter.EXTRA_ATTEMPT_ID,
                NotificationRouter.EXTRA_HOME_SCREEN,
                "type",
                "setId",
                "flashcardSetId",
                "id",
                "testId",
                "attemptId",
                "screen",
                "screenType",
                "targetScreen",
                "title",
                "eventTitle",
                "time",
                "eventTime",
                "description",
                "eventDescription",
                "note"
        ));
        Set<String> actualConsumed = new HashSet<>(NotificationRouter.CONSUMED_INTENT_KEYS);
        assertTrue(
                "CONSUMED_INTENT_KEYS missing keys: " + difference(expectedConsumed, actualConsumed),
                actualConsumed.containsAll(expectedConsumed)
        );
    }

    @Test
    public void manifestAndResourcesConfigureSingleTopFcmDefaultsAndAppBranding() throws Exception {
        File manifestFile = new File("src/main/AndroidManifest.xml");
        assertTrue("Missing AndroidManifest.xml at " + manifestFile.getAbsolutePath(), manifestFile.isFile());

        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        Document doc = factory.newDocumentBuilder().parse(manifestFile);

        // MainActivity singleTop launchMode
        boolean foundMainActivitySingleTop = false;
        NodeList activities = doc.getElementsByTagName("activity");
        for (int i = 0; i < activities.getLength(); i++) {
            Element activity = (Element) activities.item(i);
            String name = activity.getAttributeNS(ANDROID_NS, "name");
            if (".MainActivity".equals(name) || "com.doan.studyy.MainActivity".equals(name)) {
                assertEquals("singleTop", activity.getAttributeNS(ANDROID_NS, "launchMode"));
                foundMainActivitySingleTop = true;
            }
        }
        assertTrue("MainActivity must be declared with launchMode=singleTop", foundMainActivitySingleTop);

        // FCM default icon & color meta-data
        Map<String, String> metaResources = new HashMap<>();
        NodeList metaDatas = doc.getElementsByTagName("meta-data");
        for (int i = 0; i < metaDatas.getLength(); i++) {
            Element meta = (Element) metaDatas.item(i);
            metaResources.put(
                    meta.getAttributeNS(ANDROID_NS, "name"),
                    meta.getAttributeNS(ANDROID_NS, "resource")
            );
        }
        assertEquals(
                "@drawable/ic_studyy_logo",
                metaResources.get("com.google.firebase.messaging.default_notification_icon")
        );
        assertEquals(
                "@color/study_bg",
                metaResources.get("com.google.firebase.messaging.default_notification_color")
        );

        // Verify referenced resources exist
        assertTrue(R.drawable.ic_studyy_logo != 0);
        assertTrue(R.color.study_bg != 0);
    }

    // ------------------------------------------------------------------ 12. TestTakingRepository deep link

    @Test
    public void testTakingRepositoryLoadSessionDeepLinkStartsServerAttemptAndHandlesFallbackRules()
            throws Exception {
        MockWebServer server = new MockWebServer();
        server.start();
        try {
            TestTokenStore tokenStore = new TestTokenStore();
            tokenStore.accessToken = "notif-deeplink-token";
            ApiClient.installForTest(server.url("/api/v1/"), tokenStore);

            // 1. Cached exam with no active TestRecord: loadSession(testId=15, attemptId=0) must call POST /tests/15/attempts
            seedCachedExam(15L, 600L);
            String expiresIso = "2099-01-01T00:00:00Z";
            server.enqueue(new MockResponse()
                    .setResponseCode(200)
                    .setBody("{\"success\":true,\"message\":\"ok\",\"data\":{"
                            + "\"attemptId\":456,\"testId\":15,\"attemptNo\":1,"
                            + "\"totalQuestions\":1,\"expiresAt\":\"" + expiresIso + "\"}}"));

            TestTakingRepository repo = new TestTakingRepository(stubApp);
            TestTakingRepository.SessionData session = repo.loadSession(15L, 0L, false, false, 0);

            RecordedRequest req = server.takeRequest();
            assertEquals("POST", req.getMethod());
            assertEquals("/api/v1/tests/15/attempts", req.getPath());
            assertEquals(15L, session.testId);
            assertEquals(456L, session.attemptId);
            assertTrue("Expected real server attemptId > 0", session.attemptId > 0L);
            assertEquals(TestRepository.parseIsoToEpochMs(expiresIso), session.endTimeMs);

            StudyYDb.TestRecord persisted = fakeDao.getTestRecordByAttemptId(456L);
            assertNotNull("TestRecord must be persisted with server attemptId", persisted);
            assertEquals(15L, persisted.eid);
            assertEquals(456L, persisted.attemptId);

            // 2. Non-network ApiException (e.g., HTTP 409) must propagate instead of silently falling back offline
            seedCachedExam(17L, 600L);
            server.enqueue(new MockResponse()
                    .setResponseCode(409)
                    .setBody("{\"success\":false,\"message\":\"Đã hết lượt làm bài\"}"));
            try {
                repo.loadSession(17L, 0L, false, false, 0);
                fail("Expected non-network ApiException to propagate");
            } catch (ApiException expected) {
                assertEquals(ApiException.Kind.CONFLICT, expected.getKind());
            }

            // 3. NETWORK failure with cached exam falls back to local mode (attemptId == 0L)
            seedCachedExam(16L, 600L);
            server.shutdown(); // Immediate ConnectException -> ApiException.Kind.NETWORK
            TestTakingRepository.SessionData offlineFallback = repo.loadSession(16L, 0L, false, false, 0);
            assertEquals(16L, offlineFallback.testId);
            assertEquals(0L, offlineFallback.attemptId);
            assertEquals(1, offlineFallback.questions.size());
            assertTrue(offlineFallback.endTimeMs > 0L);
        } finally {
            try {
                server.shutdown();
            } catch (Exception ignored) {
            }
        }
    }

    // ------------------------------------------------------------------ helpers

    private void seedCachedExam(long testId, long durationSeconds) {
        Question q = new Question(
                testId * 100L + 1L,
                1,
                "Câu hỏi 1?",
                "Đáp án A",
                "Đáp án B",
                null,
                null,
                0,
                new long[]{1001L, 1002L, 0L, 0L}
        );
        StudyYDb.ExamInformation exam = new StudyYDb.ExamInformation();
        exam.eid = testId;
        exam.code = "CODE" + testId;
        exam.givenTitle = "Đề kiểm tra #" + testId;
        exam.desc = "Mô tả";
        exam.questionNum = 1;
        exam.givenTime = durationSeconds;
        exam.status = TestSummaryRemote.PUBLISHED;
        exam.isOwner = false;
        exam.tabType = "EXPLORE";
        exam.questions = TestRepository.serializeQuestions(Collections.singletonList(q));
        exam.answers = "A";
        fakeDao.upsertExam(exam);
    }

    private static Map<String, String> mapOf(String... keyValues) {
        Map<String, String> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < keyValues.length; i += 2) {
            map.put(keyValues[i], keyValues[i + 1]);
        }
        return map;
    }

    private static Set<String> difference(Set<String> expected, Set<String> actual) {
        Set<String> diff = new HashSet<>(expected);
        diff.removeAll(actual);
        return diff;
    }

    private static final class TestTokenStore implements TokenStore {
        @Nullable String accessToken;
        @Nullable String refreshToken;

        @Override
        @Nullable
        public String getAccessToken() {
            return accessToken;
        }

        @Override
        @Nullable
        public String getRefreshToken() {
            return refreshToken;
        }

        @Override
        public void saveSession(@NonNull AuthSession session) {
            accessToken = session.getAccessToken();
            refreshToken = session.getRefreshToken();
        }

        @Override
        public void clear() {
            accessToken = null;
            refreshToken = null;
        }

        @Override
        public boolean isLoggedIn() {
            return accessToken != null;
        }
    }
}
