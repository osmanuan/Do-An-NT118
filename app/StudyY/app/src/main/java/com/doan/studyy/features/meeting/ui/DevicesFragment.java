package com.doan.studyy.features.meeting.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.databinding.S12MeetingDevicesFragmentBinding;
import com.doan.studyy.features.meeting.viewmodel.DevicesViewModel;

public class DevicesFragment extends MeetingFragment {

    private S12MeetingDevicesFragmentBinding binding;
    private DevicesViewModel viewModel;

    public DevicesFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S12MeetingDevicesFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(DevicesViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
