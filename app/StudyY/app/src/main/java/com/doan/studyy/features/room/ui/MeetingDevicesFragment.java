package com.doan.studyy.features.room.ui;

import android.content.Context;
import android.media.AudioManager;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.databinding.S12MeetingDevicesFragmentBinding;
import com.doan.studyy.features.room.data.MeetingClient;

/** Màn "Thiết bị": xem và bật/tắt mic, camera, loa ngoài của cuộc gọi đang diễn ra. */
public final class MeetingDevicesFragment extends BaseScreenFragment {

    private S12MeetingDevicesFragmentBinding binding;

    public MeetingDevicesFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S12MeetingDevicesFragmentBinding.bind(view);

        binding.llMeetingMicCard.setOnClickListener(v -> {
            if (needCall()) {
                MeetingClient.toggleMic();
            }
        });
        binding.llMeetingCameraCard.setOnClickListener(v -> {
            if (needCall()) {
                MeetingClient.toggleCamera();
            }
        });
        binding.llMeetingSpeakerCard.setOnClickListener(v -> {
            AudioManager am = audio();
            am.setSpeakerphoneOn(!am.isSpeakerphoneOn());
            render();
        });
        binding.btnMeetingSaveReturn.setOnClickListener(v ->
                NavHostFragment.findNavController(this).popBackStack());

        MeetingClient.setListener(listener);
        render();
    }

    private final MeetingClient.Listener listener = new MeetingClient.Listener() {
            @Override
            public void onChanged() {
                if (binding != null) {
                    render();
                }
            }

            @Override
            public void onFailed(@NonNull String message) {
            }
    };

    @Override
    public void onDestroyView() {
        MeetingClient.clearListener(listener);
        binding = null;
        super.onDestroyView();
    }

    private boolean needCall() {
        if (MeetingClient.isActive()) {
            return true;
        }
        Toast.makeText(requireContext(), "Bạn chưa ở trong cuộc gọi", Toast.LENGTH_SHORT).show();
        return false;
    }

    private AudioManager audio() {
        return (AudioManager) requireContext().getSystemService(Context.AUDIO_SERVICE);
    }

    private void render() {
        boolean active = MeetingClient.isActive();
        binding.tvMeetingMicStatus.setText(!active ? "Chưa vào cuộc gọi"
                : MeetingClient.isMicOn() ? "Đang bật" : "Đã tắt");
        binding.tvMeetingCameraStatus.setText(!active ? "Chưa vào cuộc gọi"
                : MeetingClient.isCameraOn() ? "Đang bật" : "Đã tắt");
        binding.tvMeetingSpeakerStatus.setText(audio().isSpeakerphoneOn() ? "Đang bật" : "Đã tắt");
        binding.tvMeetingNetworkStatus.setText(active ? "Đã kết nối" : "Chưa kết nối");
        binding.tvMeetingParticipantsStatus.setText(active
                ? MeetingClient.people().size() + " người trong cuộc gọi"
                : "Bạn chưa ở trong cuộc gọi");
    }
}
