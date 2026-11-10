package com.doan.studyy.features.notifications.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.databinding.S13NotificationsSettingsFragmentBinding;
import com.doan.studyy.features.notifications.viewmodel.SettingsViewModel;

public class SettingsFragment extends NotificationsFragment {

    private S13NotificationsSettingsFragmentBinding binding;
    private SettingsViewModel viewModel;

    public SettingsFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S13NotificationsSettingsFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(SettingsViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
