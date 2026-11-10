package com.doan.studyy.features.test.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.databinding.S04TestEnterQuestionsFragmentBinding;
import com.doan.studyy.features.test.viewmodel.EnterQuestionsViewModel;

public class EnterQuestionsFragment extends TestFragment {

    private S04TestEnterQuestionsFragmentBinding binding;
    private EnterQuestionsViewModel viewModel;

    public EnterQuestionsFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S04TestEnterQuestionsFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(EnterQuestionsViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
