package com.doan.studyy.features.test.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.databinding.S04TestEnterManualFragmentBinding;
import com.doan.studyy.features.test.viewmodel.EnterManualViewModel;

public class EnterManualFragment extends TestFragment {

    private S04TestEnterManualFragmentBinding binding;
    private EnterManualViewModel viewModel;

    public EnterManualFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S04TestEnterManualFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(EnterManualViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
