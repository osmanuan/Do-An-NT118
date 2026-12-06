package com.doan.studyy.features.notifications.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.utils.Constants;
import com.doan.studyy.databinding.S13NotificationsSettingsFragmentBinding;

/** Màn "Cài đặt thông báo": bấm từng thẻ để bật/tắt, lưu trên máy. */
public final class NotificationsSettingsFragment extends BaseScreenFragment {

    /** Khóa lưu của từng loại; nơi phát thông báo đọc cùng khóa này. */
    public static final String KEY_GROUP_MESSAGES = "notify_group_messages";
    public static final String KEY_CALLS = "notify_calls";
    public static final String KEY_SCHEDULE = "notify_schedule";
    public static final String KEY_FLASHCARD = "notify_flashcard";

    private S13NotificationsSettingsFragmentBinding binding;

    public NotificationsSettingsFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S13NotificationsSettingsFragmentBinding.bind(view);
        SharedPreferences prefs = requireContext()
                .getSharedPreferences(Constants.PREF_NAME, Context.MODE_PRIVATE);

        bind(prefs, binding.btnNotificationsGroupMessages,
                binding.tvNotificationsGroupMessagesStatus, KEY_GROUP_MESSAGES);
        bind(prefs, binding.btnNotificationsCalls,
                binding.tvNotificationsCallsStatus, KEY_CALLS);
        bind(prefs, binding.btnNotificationsSchedule,
                binding.tvNotificationsScheduleStatus, KEY_SCHEDULE);
        bind(prefs, binding.btnNotificationsFlashcard,
                binding.tvNotificationsFlashcardStatus, KEY_FLASHCARD);
    }

    private void bind(@NonNull SharedPreferences prefs, @NonNull View card,
                      @NonNull TextView status, @NonNull String key) {
        show(status, prefs.getBoolean(key, true));
        card.setOnClickListener(v -> {
            boolean next = !prefs.getBoolean(key, true);
            prefs.edit().putBoolean(key, next).apply();
            show(status, next);
        });
    }

    private void show(@NonNull TextView status, boolean on) {
        status.setText(on ? R.string.tv_notifications_status_on : R.string.tv_notifications_status_off);
        status.setTextColor(on ? 0xFF0A8569 : 0xFF5F6B84);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
