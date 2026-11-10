package com.doan.studyy.features.test.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.databinding.S04TestExploreFragmentBinding;
import com.doan.studyy.features.test.viewmodel.ExploreViewModel;

public class ExploreFragment extends TestFragment {

    private S04TestExploreFragmentBinding binding;
    private ExploreViewModel viewModel;

    public ExploreFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S04TestExploreFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(ExploreViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
