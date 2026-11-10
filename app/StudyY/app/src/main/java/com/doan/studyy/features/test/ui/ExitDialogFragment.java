package com.doan.studyy.features.test.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.databinding.S04TestExitDialogBinding;
import com.doan.studyy.features.test.viewmodel.ExitDialogViewModel;

public class ExitDialogFragment extends TestFragment {

    private S04TestExitDialogBinding binding;
    private ExitDialogViewModel viewModel;

    public ExitDialogFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S04TestExitDialogBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(ExitDialogViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
