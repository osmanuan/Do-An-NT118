package com.doan.studyy.features.notifications.tracking;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Build;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.doan.studyy.MainActivity;
import com.doan.studyy.R;
import com.doan.studyy.StudyYApplication;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Handler FCM dùng chung cho toàn bộ các tracking service ({@code notifications},
 * {@code flashcard}, {@code test}, {@code calendar/event}).
 */
public class FireBaseMessagingService extends FirebaseMessagingService {

    private static final String TAG = "StudyYFcmService";
    private static final AtomicInteger NEXT_NOTIFICATION_ID = new AtomicInteger(10_000);

    public FireBaseMessagingService() {
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
        super.onMessageReceived(remoteMessage);
        handleRemoteMessage(this, remoteMessage);
    }

    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
        Log.d(TAG, "FCM token refreshed");
    }

    public static void handleRemoteMessage(
            @NonNull Context context,
            @NonNull RemoteMessage remoteMessage
    ) {
        RemoteMessage.Notification notification = remoteMessage.getNotification();
        String notifTitle = notification != null ? notification.getTitle() : null;
        String notifBody = notification != null ? notification.getBody() : null;
        dispatchNotification(context, notifTitle, notifBody, remoteMessage.getData());
    }

    public static void dispatchNotification(
            @NonNull Context context,
            @Nullable String notifTitle,
            @Nullable String notifBody,
            @Nullable Map<String, String> data
    ) {
        NotificationRouter.RouteSpec spec = NotificationRouter.resolve(
                notifTitle,
                notifBody,
                data,
                resolveFallbacks(context)
        );
        if (spec == null) {
            Log.w(TAG, "Ignored FCM message with missing or unknown type");
            return;
        }

        StudyYApplication.createNotificationChannels(context);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
            Log.w(TAG, "POST_NOTIFICATIONS permission not granted; skipping notification");
            return;
        }

        int notificationId = nextNotificationId();
        Intent launchIntent = buildLaunchIntent(context, spec);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Notification notification = buildNotification(context, spec, pendingIntent);
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager == null) {
            return;
        }
        try {
            manager.notify(notificationId, notification);
        } catch (SecurityException e) {
            Log.w(TAG, "SecurityException posting notification", e);
        } catch (RuntimeException e) {
            Log.w(TAG, "Failed to post notification", e);
        }
    }

    @NonNull
    public static Intent buildLaunchIntent(
            @NonNull Context context,
            @NonNull NotificationRouter.RouteSpec spec
    ) {
        Intent intent = new Intent(context, MainActivity.class);
        intent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TOP
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP
        );
        intent.putExtra(NotificationRouter.EXTRA_NOTIF_TYPE, spec.type);
        if (spec.flashcardSetId > 0L) {
            intent.putExtra(NotificationRouter.EXTRA_FLASHCARD_SET_ID, spec.flashcardSetId);
        }
        if (spec.testId > 0L) {
            intent.putExtra(NotificationRouter.EXTRA_TEST_ID, spec.testId);
        }
        if (spec.attemptId > 0L) {
            intent.putExtra(NotificationRouter.EXTRA_ATTEMPT_ID, spec.attemptId);
        }
        if (!spec.homeScreenType.isEmpty()) {
            intent.putExtra(NotificationRouter.EXTRA_HOME_SCREEN, spec.homeScreenType);
        }
        return intent;
    }

    @NonNull
    public static Notification buildNotification(
            @NonNull Context context,
            @NonNull NotificationRouter.RouteSpec spec,
            @NonNull PendingIntent pendingIntent
    ) {
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, spec.channelId)
                .setSmallIcon(R.drawable.ic_studyy_logo)
                .setColor(ContextCompat.getColor(context, R.color.study_bg))
                .setContentTitle(spec.title)
                .setContentText(spec.contentText)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(spec.bigText))
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(pendingIntent);

        Bitmap largeIcon = BitmapFactory.decodeResource(
                context.getResources(),
                R.drawable.ic_studyy_logo
        );
        if (largeIcon != null) {
            builder.setLargeIcon(largeIcon);
        }
        return builder.build();
    }

    private static int nextNotificationId() {
        int id = NEXT_NOTIFICATION_ID.getAndIncrement();
        if (id <= 0) {
            NEXT_NOTIFICATION_ID.compareAndSet(id + 1, 10_000);
            return 10_000;
        }
        return id;
    }

    @NonNull
    private static NotificationRouter.FallbackTexts resolveFallbacks(@NonNull Context context) {
        return new NotificationRouter.FallbackTexts(
                getStringOrDefault(context, R.string.notif_flashcard_default_title, NotificationRouter.DEFAULT_FLASHCARD_TITLE),
                getStringOrDefault(context, R.string.notif_flashcard_default_body, NotificationRouter.DEFAULT_FLASHCARD_BODY),
                getStringOrDefault(context, R.string.notif_test_default_title, NotificationRouter.DEFAULT_TEST_TITLE),
                getStringOrDefault(context, R.string.notif_test_default_body, NotificationRouter.DEFAULT_TEST_BODY),
                getStringOrDefault(context, R.string.notif_event_default_title, NotificationRouter.DEFAULT_EVENT_TITLE),
                getStringOrDefault(context, R.string.notif_event_default_body, NotificationRouter.DEFAULT_EVENT_BODY)
        );
    }

    @NonNull
    private static String getStringOrDefault(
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
}