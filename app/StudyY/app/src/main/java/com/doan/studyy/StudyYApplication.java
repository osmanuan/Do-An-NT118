package com.doan.studyy;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.data.local.pref.SessionManager;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Giữ hai dependency toàn cục cần {@code Context}:
 * {@link SessionManager} và {@link ApiClient}, đồng thời khởi tạo các
 * {@link NotificationChannel} cho thông báo đẩy (flashcard, test, event).
 *
 * <p>Khởi tạo ở đây thay vì trong {@code MainActivity} để mọi entry point
 * (Activity, BroadcastReceiver, WorkManager...) đều có client dùng được,
 * và để không khởi tạo lại khi Activity bị tạo lại.
 */
public final class StudyYApplication extends Application {

    public static final String CHANNEL_ID_FLASHCARD = "flashcard";
    public static final String CHANNEL_ID_TEST = "test";
    public static final String CHANNEL_ID_EVENT = "event";

    @Nullable
    private static volatile StudyYApplication instance;

    private static final List<ChannelSpec> CHANNEL_SPECS = Collections.unmodifiableList(Arrays.asList(
            new ChannelSpec(
                    CHANNEL_ID_FLASHCARD,
                    R.string.notif_channel_flashcard_name,
                    R.string.notif_channel_flashcard_desc,
                    "Flashcard",
                    "Thông báo nhắc ôn tập và cập nhật bộ thẻ Flashcard",
                    NotificationManager.IMPORTANCE_HIGH
            ),
            new ChannelSpec(
                    CHANNEL_ID_TEST,
                    R.string.notif_channel_test_name,
                    R.string.notif_channel_test_desc,
                    "Luyện đề",
                    "Thông báo bài kiểm tra và nhắc nhở luyện đề",
                    NotificationManager.IMPORTANCE_HIGH
            ),
            new ChannelSpec(
                    CHANNEL_ID_EVENT,
                    R.string.notif_channel_event_name,
                    R.string.notif_channel_event_desc,
                    "Lịch học & sự kiện",
                    "Thông báo nhắc lịch học và sự kiện sắp diễn ra",
                    NotificationManager.IMPORTANCE_HIGH
            )
    ));

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        initialize(this);
        createNotificationChannels(this);
    }

    /**
     * Tách khỏi {@link #onCreate()} để test gọi được mà không cần
     * Application thật.
     */
    static void initialize(@NonNull Application application) {
        SessionManager sessionManager = SessionManager.install(application);
        ApiClient.install(sessionManager);
    }

    /**
     * Giữ tương thích ngược với stub cũ; tạo 3 kênh thông báo nếu đã có Application context.
     */
    public static void CreateNotificationChannel() {
        Context context = instance;
        if (context != null) {
            createNotificationChannels(context);
        }
    }

    /**
     * Tạo 3 {@link NotificationChannel} ({@code flashcard}, {@code test}, {@code event})
     * an toàn và idempotent trên Android O+.
     */
    public static void createNotificationChannels(@Nullable Context context) {
        if (context == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager == null) {
            return;
        }
        List<NotificationChannel> channels = new ArrayList<>(CHANNEL_SPECS.size());
        for (ChannelSpec spec : CHANNEL_SPECS) {
            NotificationChannel channel = new NotificationChannel(
                    spec.id,
                    resolveString(context, spec.nameResId, spec.defaultName),
                    spec.importance
            );
            channel.setDescription(resolveString(context, spec.descriptionResId, spec.defaultDescription));
            channel.enableVibration(true);
            channel.setShowBadge(true);
            channels.add(channel);
        }
        manager.createNotificationChannels(channels);
    }

    @NonNull
    public static List<ChannelSpec> getChannelSpecs() {
        return CHANNEL_SPECS;
    }

    @NonNull
    private static String resolveString(
            @NonNull Context context,
            @StringRes int resId,
            @NonNull String fallback
    ) {
        try {
            String value = context.getString(resId);
            if (value != null && !value.trim().isEmpty()) {
                return value;
            }
        } catch (RuntimeException ignored) {
        }
        return fallback;
    }

    /** Metadata thuần Java cho từng {@link NotificationChannel} để kiểm thử không cần Robolectric. */
    public static final class ChannelSpec {
        @NonNull public final String id;
        @StringRes public final int nameResId;
        @StringRes public final int descriptionResId;
        @NonNull public final String defaultName;
        @NonNull public final String defaultDescription;
        public final int importance;

        public ChannelSpec(
                @NonNull String id,
                @StringRes int nameResId,
                @StringRes int descriptionResId,
                @NonNull String defaultName,
                @NonNull String defaultDescription,
                int importance
        ) {
            this.id = id;
            this.nameResId = nameResId;
            this.descriptionResId = descriptionResId;
            this.defaultName = defaultName;
            this.defaultDescription = defaultDescription;
            this.importance = importance;
        }
    }
}
