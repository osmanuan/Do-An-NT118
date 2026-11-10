package com.doan.studyy.features.test.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.databinding.S04TestDetailsFragmentBinding;
import com.doan.studyy.features.test.viewmodel.DetailsViewModel;

public class DetailsFragment extends TestFragment {

    private S04TestDetailsFragmentBinding binding;
    private DetailsViewModel viewModel;

    public DetailsFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S04TestDetailsFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(DetailsViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
