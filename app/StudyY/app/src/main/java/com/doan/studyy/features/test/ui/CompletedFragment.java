package com.doan.studyy.features.test.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.databinding.S04TestCompletedFragmentBinding;
import com.doan.studyy.features.test.viewmodel.CompletedViewModel;

public class CompletedFragment extends TestFragment {

    private S04TestCompletedFragmentBinding binding;
    private CompletedViewModel viewModel;

    public CompletedFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S04TestCompletedFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(CompletedViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
