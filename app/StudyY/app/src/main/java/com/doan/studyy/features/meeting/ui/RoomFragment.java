package com.doan.studyy.features.meeting.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.databinding.S12MeetingRoomFragmentBinding;
import com.doan.studyy.features.meeting.viewmodel.RoomViewModel;

public class RoomFragment extends MeetingFragment {

    private S12MeetingRoomFragmentBinding binding;
    private RoomViewModel viewModel;

    public RoomFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S12MeetingRoomFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(RoomViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
