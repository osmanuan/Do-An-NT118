package com.doan.studyy.features.notifications.tracking;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.R;
import com.doan.studyy.StudyYApplication;
import com.doan.studyy.features.calendar.tracking.EventFireBaseMessagingService;
import com.doan.studyy.features.flashcard.tracking.FlashcardFireBaseMessagingService;
import com.doan.studyy.features.test.tracking.TestFireBaseMessagingService;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Bộ phân tích payload FCM và định tuyến deep-link thuần Java (không phụ thuộc
 * {@code Intent}/{@code Bundle}/{@code Context} ở tầng quyết định để test JVM
 * chạy ổn định không cần Robolectric).
 */
public final class NotificationRouter {

    public static final String TYPE_FLASHCARD = "flashcard";
    public static final String TYPE_TEST = "test";
    public static final String TYPE_EVENT = "event";
    public static final String TYPE_SCHEDULE_ALIAS = "schedule";

    public static final String CHANNEL_FLASHCARD = StudyYApplication.CHANNEL_ID_FLASHCARD;
    public static final String CHANNEL_TEST = StudyYApplication.CHANNEL_ID_TEST;
    public static final String CHANNEL_EVENT = StudyYApplication.CHANNEL_ID_EVENT;

    public static final String HOME_SCREEN_HOME = "home";
    public static final String HOME_SCREEN_VIEW_ALL = "home_view_all";

    public static final String EXTRA_NOTIF_TYPE = "studyy_notif_type";
    public static final String EXTRA_FLASHCARD_SET_ID = "studyy_notif_flashcard_set_id";
    public static final String EXTRA_TEST_ID = "studyy_notif_test_id";
    public static final String EXTRA_ATTEMPT_ID = "studyy_notif_attempt_id";
    public static final String EXTRA_HOME_SCREEN = "studyy_notif_home_screen";

    /**
     * Toàn bộ khóa {@code EXTRA_NOTIF_*} và khóa thô của FCM cần xóa khỏi
     * {@code Intent} sau khi {@code MainActivity} xử lý deep-link.
     */
    public static final List<String> CONSUMED_INTENT_KEYS = Collections.unmodifiableList(Arrays.asList(
            EXTRA_NOTIF_TYPE,
            EXTRA_FLASHCARD_SET_ID,
            EXTRA_TEST_ID,
            EXTRA_ATTEMPT_ID,
            EXTRA_HOME_SCREEN,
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

    public static final String DEFAULT_FLASHCARD_TITLE = "Nhắc ôn tập Flashcard";
    public static final String DEFAULT_FLASHCARD_BODY = "Mở ứng dụng để tiếp tục ôn tập bộ thẻ của bạn.";
    public static final String DEFAULT_TEST_TITLE = "Nhắc luyện đề StudyY";
    public static final String DEFAULT_TEST_BODY = "Mở ứng dụng để xem và làm bài kiểm tra.";
    public static final String DEFAULT_EVENT_TITLE = "Sự kiện lịch học";
    public static final String DEFAULT_EVENT_BODY = "Bạn có lịch học hoặc sự kiện sắp diễn ra.";

    private NotificationRouter() {
        throw new AssertionError("No instance for NotificationRouter");
    }

    @Nullable
    public static RouteSpec resolve(
            @Nullable String notifTitle,
            @Nullable String notifBody,
            @Nullable Map<String, String> data
    ) {
        return resolve(notifTitle, notifBody, data, FallbackTexts.DEFAULTS);
    }

    @Nullable
    public static RouteSpec resolve(
            @Nullable String notifTitle,
            @Nullable String notifBody,
            @Nullable Map<String, String> data,
            @Nullable FallbackTexts fallbacks
    ) {
        String rawType = firstNonBlank(data, "type", EXTRA_NOTIF_TYPE);
        String normalizedType = normalizeType(rawType);
        if (normalizedType == null) {
            return null;
        }
        FallbackTexts resolvedFallbacks = fallbacks != null ? fallbacks : FallbackTexts.DEFAULTS;
        switch (normalizedType) {
            case TYPE_FLASHCARD:
                return FlashcardFireBaseMessagingService.buildRouteSpec(
                        notifTitle, notifBody, data, resolvedFallbacks);
            case TYPE_TEST:
                return TestFireBaseMessagingService.buildRouteSpec(
                        notifTitle, notifBody, data, resolvedFallbacks);
            case TYPE_EVENT:
                return EventFireBaseMessagingService.buildRouteSpec(
                        notifTitle, notifBody, data, resolvedFallbacks);
            default:
                return null;
        }
    }

    /**
     * Trích xuất an toàn các cặp {@code String}/{@link Number} từ {@code Bundle}
     * thô của FCM launcher intent, bỏ qua các giá trị kiểu khác để tránh
     * {@link ClassCastException}.
     */
    @NonNull
    public static Map<String, String> normalizeRawExtras(@Nullable Map<String, ?> rawExtras) {
        if (rawExtras == null || rawExtras.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<String, String> clean = new LinkedHashMap<>();
        for (Map.Entry<String, ?> entry : rawExtras.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            if (key == null || value == null) {
                continue;
            }
            if (value instanceof String) {
                clean.put(key, (String) value);
            } else if (value instanceof Number) {
                clean.put(key, String.valueOf(value));
            }
        }
        return Collections.unmodifiableMap(clean);
    }

    @Nullable
    public static String normalizeType(@Nullable String rawType) {
        if (rawType == null) {
            return null;
        }
        String normalized = rawType.trim().toLowerCase(Locale.ROOT);
        if (normalized.isEmpty()) {
            return null;
        }
        if (TYPE_FLASHCARD.equals(normalized)) {
            return TYPE_FLASHCARD;
        }
        if (TYPE_TEST.equals(normalized)) {
            return TYPE_TEST;
        }
        if (TYPE_EVENT.equals(normalized) || TYPE_SCHEDULE_ALIAS.equals(normalized)) {
            return TYPE_EVENT;
        }
        return null;
    }

    @NonNull
    public static String normalizeHomeScreen(@Nullable String rawScreen) {
        if (rawScreen == null) {
            return HOME_SCREEN_HOME;
        }
        String normalized = rawScreen.trim().toLowerCase(Locale.ROOT);
        if (HOME_SCREEN_VIEW_ALL.equals(normalized)
                || "view_all".equals(normalized)
                || "all".equals(normalized)
                || "cl_home_view_all_root".equals(normalized)) {
            return HOME_SCREEN_VIEW_ALL;
        }
        return HOME_SCREEN_HOME;
    }

    @IdRes
    public static int resolveHomeDestinationId(@Nullable String homeScreenType) {
        return HOME_SCREEN_VIEW_ALL.equals(normalizeHomeScreen(homeScreenType))
                ? R.id.cl_home_view_all_root
                : R.id.cl_home_root;
    }

    public static long parsePositiveLong(@Nullable String raw) {
        if (raw == null) {
            return 0L;
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return 0L;
        }
        try {
            long value = Long.parseLong(trimmed);
            return value > 0L ? value : 0L;
        } catch (NumberFormatException ignored) {
            return 0L;
        }
    }

    public static long firstPositiveLong(
            @Nullable Map<String, String> data,
            @NonNull String... keys
    ) {
        if (data == null || data.isEmpty()) {
            return 0L;
        }
        for (String key : keys) {
            long parsed = parsePositiveLong(data.get(key));
            if (parsed > 0L) {
                return parsed;
            }
        }
        return 0L;
    }

    @Nullable
    public static String firstNonBlank(
            @Nullable Map<String, String> data,
            @NonNull String... keys
    ) {
        if (data == null || data.isEmpty()) {
            return null;
        }
        for (String key : keys) {
            String value = data.get(key);
            if (value != null && !value.trim().isEmpty()) {
                return value.trim();
            }
        }
        return null;
    }

    @Nullable
    public static String firstNonBlankText(@Nullable String... candidates) {
        if (candidates == null) {
            return null;
        }
        for (String candidate : candidates) {
            if (candidate != null && !candidate.trim().isEmpty()) {
                return candidate.trim();
            }
        }
        return null;
    }

    @NonNull
    public static String nonNullOrDefault(@Nullable String value, @NonNull String fallback) {
        return (value != null && !value.trim().isEmpty()) ? value.trim() : fallback;
    }

    /** Chuỗi mặc định theo ngôn ngữ khi payload thiếu tiêu đề hoặc nội dung. */
    public static final class FallbackTexts {
        public static final FallbackTexts DEFAULTS = new FallbackTexts(
                DEFAULT_FLASHCARD_TITLE,
                DEFAULT_FLASHCARD_BODY,
                DEFAULT_TEST_TITLE,
                DEFAULT_TEST_BODY,
                DEFAULT_EVENT_TITLE,
                DEFAULT_EVENT_BODY
        );

        @NonNull public final String flashcardDefaultTitle;
        @NonNull public final String flashcardDefaultBody;
        @NonNull public final String testDefaultTitle;
        @NonNull public final String testDefaultBody;
        @NonNull public final String eventDefaultTitle;
        @NonNull public final String eventDefaultBody;

        public FallbackTexts(
                @NonNull String flashcardDefaultTitle,
                @NonNull String flashcardDefaultBody,
                @NonNull String testDefaultTitle,
                @NonNull String testDefaultBody,
                @NonNull String eventDefaultTitle,
                @NonNull String eventDefaultBody
        ) {
            this.flashcardDefaultTitle = flashcardDefaultTitle;
            this.flashcardDefaultBody = flashcardDefaultBody;
            this.testDefaultTitle = testDefaultTitle;
            this.testDefaultBody = testDefaultBody;
            this.eventDefaultTitle = eventDefaultTitle;
            this.eventDefaultBody = eventDefaultBody;
        }
    }

    /** Kết quả phân giải bất biến cho một thông báo FCM và đích điều hướng tương ứng. */
    public static final class RouteSpec {
        @NonNull public final String type;
        @NonNull public final String channelId;
        @NonNull public final String title;
        @NonNull public final String contentText;
        @NonNull public final String bigText;
        @IdRes public final int destinationId;
        public final long flashcardSetId;
        public final long testId;
        public final long attemptId;
        @NonNull public final String homeScreenType;

        public RouteSpec(
                @NonNull String type,
                @NonNull String channelId,
                @NonNull String title,
                @NonNull String contentText,
                @NonNull String bigText,
                @IdRes int destinationId,
                long flashcardSetId,
                long testId,
                long attemptId,
                @NonNull String homeScreenType
        ) {
            this.type = type;
            this.channelId = channelId;
            this.title = title;
            this.contentText = contentText;
            this.bigText = bigText;
            this.destinationId = destinationId;
            this.flashcardSetId = flashcardSetId;
            this.testId = testId;
            this.attemptId = attemptId;
            this.homeScreenType = homeScreenType;
        }

        @NonNull
        public String getType() {
            return type;
        }

        @NonNull
        public String getChannelId() {
            return channelId;
        }

        @NonNull
        public String getTitle() {
            return title;
        }

        @NonNull
        public String getContentText() {
            return contentText;
        }

        @NonNull
        public String getBigText() {
            return bigText;
        }

        @IdRes
        public int getDestinationId() {
            return destinationId;
        }

        public long getFlashcardSetId() {
            return flashcardSetId;
        }

        public long getTestId() {
            return testId;
        }

        public long getAttemptId() {
            return attemptId;
        }

        @NonNull
        public String getHomeScreenType() {
            return homeScreenType;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof RouteSpec)) return false;
            RouteSpec that = (RouteSpec) o;
            return destinationId == that.destinationId
                    && flashcardSetId == that.flashcardSetId
                    && testId == that.testId
                    && attemptId == that.attemptId
                    && type.equals(that.type)
                    && channelId.equals(that.channelId)
                    && title.equals(that.title)
                    && contentText.equals(that.contentText)
                    && bigText.equals(that.bigText)
                    && homeScreenType.equals(that.homeScreenType);
        }

        @Override
        public int hashCode() {
            return Objects.hash(
                    type, channelId, title, contentText, bigText,
                    destinationId, flashcardSetId, testId, attemptId, homeScreenType
            );
        }

        @NonNull
        @Override
        public String toString() {
            return "RouteSpec{"
                    + "type='" + type + '\''
                    + ", channelId='" + channelId + '\''
                    + ", title='" + title + '\''
                    + ", destinationId=" + destinationId
                    + ", flashcardSetId=" + flashcardSetId
                    + ", testId=" + testId
                    + ", attemptId=" + attemptId
                    + ", homeScreenType='" + homeScreenType + '\''
                    + '}';
        }
    }
}
