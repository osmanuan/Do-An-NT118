package com.doan.studyy.features.test.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.databinding.S04TestResultsFragmentBinding;
import com.doan.studyy.features.test.viewmodel.ResultsViewModel;

public class ResultsFragment extends TestFragment {

    private S04TestResultsFragmentBinding binding;
    private ResultsViewModel viewModel;

    public ResultsFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S04TestResultsFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(ResultsViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
