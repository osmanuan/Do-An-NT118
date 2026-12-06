package com.doan.studyy.features.flashcard.tracking;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.R;
import com.doan.studyy.features.notifications.tracking.FireBaseMessagingService;
import com.doan.studyy.features.notifications.tracking.NotificationRouter;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.Map;

/**
 * Dịch vụ FCM cho tính năng Flashcard: ủy quyền xử lý hiển thị về
 * {@link FireBaseMessagingService} và cung cấp {@link #buildRouteSpec} cho
 * {@link NotificationRouter}.
 */
public class FlashcardFireBaseMessagingService extends FirebaseMessagingService {

    public FlashcardFireBaseMessagingService() {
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
        long setId = NotificationRouter.firstPositiveLong(
                data,
                "setId",
                "flashcardSetId",
                "id",
                NotificationRouter.EXTRA_FLASHCARD_SET_ID
        );
        int destinationId = setId > 0L
                ? R.id.cl_flashcard_card_base_root
                : R.id.cl_flashcard_base_root;

        String title = NotificationRouter.nonNullOrDefault(
                NotificationRouter.firstNonBlankText(
                        notifTitle,
                        NotificationRouter.firstNonBlank(data, "title")
                ),
                fallbacks.flashcardDefaultTitle
        );
        String body = NotificationRouter.nonNullOrDefault(
                NotificationRouter.firstNonBlankText(
                        notifBody,
                        NotificationRouter.firstNonBlank(data, "body")
                ),
                fallbacks.flashcardDefaultBody
        );

        return new NotificationRouter.RouteSpec(
                NotificationRouter.TYPE_FLASHCARD,
                NotificationRouter.CHANNEL_FLASHCARD,
                title,
                body,
                body,
                destinationId,
                setId,
                0L,
                0L,
                ""
        );
    }
}
