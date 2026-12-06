package com.doan.studyy.features.calendar.tracking;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.features.notifications.tracking.FireBaseMessagingService;
import com.doan.studyy.features.notifications.tracking.NotificationRouter;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.Map;

/**
 * Dịch vụ FCM cho tính năng Lịch học &amp; sự kiện: ủy quyền xử lý hiển thị về
 * {@link FireBaseMessagingService} và cung cấp {@link #buildRouteSpec} cho
 * {@link NotificationRouter}.
 */
public class EventFireBaseMessagingService extends FirebaseMessagingService {

    public EventFireBaseMessagingService() {
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
        super.onMessageReceived(remoteMessage);
        FireBaseMessagingService.handleRemoteMessage(this, remoteMessage);
    }

    @NonNull
    public static NotificationRouter.RouteSpec buildRouteSpec(
            @Nullable String notifTitle,
            @Nullable String notifBody,
            @Nullable Map<String, String> data
    ) {
        return buildRouteSpec(
                notifTitle,
                notifBody,
                data,
                NotificationRouter.FallbackTexts.DEFAULTS
        );
    }

    @NonNull
    public static NotificationRouter.RouteSpec buildRouteSpec(
            @Nullable String notifTitle,
            @Nullable String notifBody,
            @Nullable Map<String, String> data,
            @NonNull NotificationRouter.FallbackTexts fallbacks
    ) {
        String title = NotificationRouter.nonNullOrDefault(
                NotificationRouter.firstNonBlankText(
                        NotificationRouter.firstNonBlank(data, "title", "eventTitle"),
                        notifTitle
                ),
                fallbacks.eventDefaultTitle
        );

        String time = NotificationRouter.firstNonBlank(data, "time", "eventTime");
        String dataDescription = NotificationRouter.firstNonBlank(
                data,
                "description",
                "eventDescription",
                "note"
        );
        String bodyFallback = NotificationRouter.firstNonBlankText(
                notifBody,
                NotificationRouter.firstNonBlank(data, "body")
        );

        String contentText;
        String bigText;
        if (time != null && dataDescription != null) {
            contentText = time + " • " + dataDescription;
            bigText = time + "\n" + dataDescription;
        } else if (time != null) {
            if (bodyFallback != null && !bodyFallback.equals(time)) {
                if (bodyFallback.startsWith(time)) {
                    contentText = bodyFallback;
                    bigText = bodyFallback;
                } else {
                    contentText = time + " • " + bodyFallback;
                    bigText = time + "\n" + bodyFallback;
                }
            } else {
                contentText = time;
                bigText = time;
            }
        } else if (dataDescription != null) {
            contentText = dataDescription;
            bigText = dataDescription;
        } else if (bodyFallback != null) {
            contentText = bodyFallback;
            bigText = bodyFallback;
        } else {
            contentText = fallbacks.eventDefaultBody;
            bigText = fallbacks.eventDefaultBody;
        }

        String rawScreen = NotificationRouter.firstNonBlank(
                data,
                "screen",
                "screenType",
                "targetScreen",
                NotificationRouter.EXTRA_HOME_SCREEN
        );
        String homeScreenType = NotificationRouter.normalizeHomeScreen(rawScreen);
        int destinationId = NotificationRouter.resolveHomeDestinationId(homeScreenType);

        return new NotificationRouter.RouteSpec(
                NotificationRouter.TYPE_EVENT,
                NotificationRouter.CHANNEL_EVENT,
                title,
                contentText,
                bigText,
                destinationId,
                0L,
                0L,
                0L,
                homeScreenType
        );
    }
}
