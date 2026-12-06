package com.doan.studyy.features.test.tracking;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.R;
import com.doan.studyy.features.notifications.tracking.FireBaseMessagingService;
import com.doan.studyy.features.notifications.tracking.NotificationRouter;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.Map;

/**
 * Dịch vụ FCM cho tính năng Luyện đề: ủy quyền xử lý hiển thị về
 * {@link FireBaseMessagingService} và cung cấp {@link #buildRouteSpec} cho
 * {@link NotificationRouter}.
 */
public class TestFireBaseMessagingService extends FirebaseMessagingService {

    public TestFireBaseMessagingService() {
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
        long testId = NotificationRouter.firstPositiveLong(
                data,
                "testId",
                "id",
                NotificationRouter.EXTRA_TEST_ID
        );
        long attemptId = testId > 0L
                ? NotificationRouter.firstPositiveLong(
                        data,
                        "attemptId",
                        NotificationRouter.EXTRA_ATTEMPT_ID
                )
                : 0L;
        int destinationId = testId > 0L
                ? R.id.cl_test_taking_root
                : R.id.cl_test_explore_root;

        String title = NotificationRouter.nonNullOrDefault(
                NotificationRouter.firstNonBlankText(
                        notifTitle,
                        NotificationRouter.firstNonBlank(data, "title")
                ),
                fallbacks.testDefaultTitle
        );
        String body = NotificationRouter.nonNullOrDefault(
                NotificationRouter.firstNonBlankText(
                        notifBody,
                        NotificationRouter.firstNonBlank(data, "body")
                ),
                fallbacks.testDefaultBody
        );

        return new NotificationRouter.RouteSpec(
                NotificationRouter.TYPE_TEST,
                NotificationRouter.CHANNEL_TEST,
                title,
                body,
                body,
                destinationId,
                0L,
                testId,
                attemptId,
                ""
        );
    }
}
