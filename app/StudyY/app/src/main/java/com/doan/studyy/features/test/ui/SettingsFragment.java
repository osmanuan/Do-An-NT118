package com.doan.studyy.features.test.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.databinding.S04TestSettingsFragmentBinding;
import com.doan.studyy.features.test.viewmodel.SettingsViewModel;

public class SettingsFragment extends TestFragment {

    private S04TestSettingsFragmentBinding binding;
    private SettingsViewModel viewModel;

    public SettingsFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S04TestSettingsFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(SettingsViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
