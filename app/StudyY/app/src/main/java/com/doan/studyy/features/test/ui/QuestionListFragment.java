package com.doan.studyy.features.test.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.databinding.S04TestQuestionListFragmentBinding;
import com.doan.studyy.features.test.viewmodel.QuestionListViewModel;

public class QuestionListFragment extends TestFragment {

    private S04TestQuestionListFragmentBinding binding;
    private QuestionListViewModel viewModel;

    public QuestionListFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S04TestQuestionListFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(QuestionListViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
