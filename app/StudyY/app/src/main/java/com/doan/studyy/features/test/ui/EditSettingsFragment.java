package com.doan.studyy.features.test.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.databinding.S04TestEditSettingsFragmentBinding;
import com.doan.studyy.features.test.viewmodel.EditSettingsViewModel;

public class EditSettingsFragment extends TestFragment {

    private S04TestEditSettingsFragmentBinding binding;
    private EditSettingsViewModel viewModel;

    public EditSettingsFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S04TestEditSettingsFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(EditSettingsViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
