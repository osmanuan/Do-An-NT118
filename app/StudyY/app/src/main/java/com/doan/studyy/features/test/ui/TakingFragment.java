package com.doan.studyy.features.test.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.databinding.S04TestTakingFragmentBinding;
import com.doan.studyy.features.test.viewmodel.TakingViewModel;

public class TakingFragment extends TestFragment {

    private S04TestTakingFragmentBinding binding;
    private TakingViewModel viewModel;

    public TakingFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S04TestTakingFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(TakingViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
