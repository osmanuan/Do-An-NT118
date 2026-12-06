package com.doan.studyy;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.app.NotificationManager;

import com.doan.studyy.features.test.TestDbTestSupport;

import org.junit.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Black-box acceptance tests for notification channel definitions and safe/idempotent
 * channel creation in {@link StudyYApplication}.
 */
public class StudyYApplicationChannelTest {

    @Test
    public void channelIdConstantsMatchFeatureNames() {
        assertEquals("flashcard", StudyYApplication.CHANNEL_ID_FLASHCARD);
        assertEquals("test", StudyYApplication.CHANNEL_ID_TEST);
        assertEquals("event", StudyYApplication.CHANNEL_ID_EVENT);
    }

    @Test
    public void channelSpecsDefineThreeHighImportanceChannelsWithNonEmptyMetadata() {
        List<StudyYApplication.ChannelSpec> specs = StudyYApplication.getChannelSpecs();
        assertNotNull(specs);
        assertEquals(3, specs.size());

        Map<String, StudyYApplication.ChannelSpec> byId = new LinkedHashMap<>();
        for (StudyYApplication.ChannelSpec spec : specs) {
            assertNotNull(spec);
            assertNotNull(spec.id);
            assertFalse("Channel id must not be blank", spec.id.trim().isEmpty());
            assertTrue("Channel nameResId must be valid", spec.nameResId != 0);
            assertTrue("Channel descriptionResId must be valid", spec.descriptionResId != 0);
            assertNotNull(spec.defaultName);
            assertFalse("Channel defaultName must not be blank", spec.defaultName.trim().isEmpty());
            assertNotNull(spec.defaultDescription);
            assertFalse(
                    "Channel defaultDescription must not be blank",
                    spec.defaultDescription.trim().isEmpty()
            );
            assertEquals(
                    "Channel " + spec.id + " must use IMPORTANCE_HIGH",
                    NotificationManager.IMPORTANCE_HIGH,
                    spec.importance
            );
            byId.put(spec.id, spec);
        }

        assertEquals(3, byId.size());
        assertTrue(byId.containsKey(StudyYApplication.CHANNEL_ID_FLASHCARD));
        assertTrue(byId.containsKey(StudyYApplication.CHANNEL_ID_TEST));
        assertTrue(byId.containsKey(StudyYApplication.CHANNEL_ID_EVENT));

        assertEquals(
                R.string.notif_channel_flashcard_name,
                byId.get(StudyYApplication.CHANNEL_ID_FLASHCARD).nameResId
        );
        assertEquals(
                R.string.notif_channel_flashcard_desc,
                byId.get(StudyYApplication.CHANNEL_ID_FLASHCARD).descriptionResId
        );
        assertEquals(
                R.string.notif_channel_test_name,
                byId.get(StudyYApplication.CHANNEL_ID_TEST).nameResId
        );
        assertEquals(
                R.string.notif_channel_test_desc,
                byId.get(StudyYApplication.CHANNEL_ID_TEST).descriptionResId
        );
        assertEquals(
                R.string.notif_channel_event_name,
                byId.get(StudyYApplication.CHANNEL_ID_EVENT).nameResId
        );
        assertEquals(
                R.string.notif_channel_event_desc,
                byId.get(StudyYApplication.CHANNEL_ID_EVENT).descriptionResId
        );
    }

    @Test
    public void createNotificationChannelsIsNullSafeAndIdempotent() {
        // Legacy static stub without attached Application instance must not throw
        StudyYApplication.CreateNotificationChannel();
        StudyYApplication.CreateNotificationChannel();

        // Null Context must not throw
        StudyYApplication.createNotificationChannels(null);

        // Repeated calls with an Application Context must be idempotent and safe
        Application stubApp = TestDbTestSupport.createStubApplication();
        StudyYApplication.createNotificationChannels(stubApp);
        StudyYApplication.createNotificationChannels(stubApp);
    }
}
