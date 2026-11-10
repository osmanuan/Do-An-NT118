package com.doan.studyy.features.test.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.databinding.S04TestReviewWrongFragmentBinding;
import com.doan.studyy.features.test.viewmodel.ReviewWrongViewModel;

public class ReviewWrongFragment extends TestFragment {

    private S04TestReviewWrongFragmentBinding binding;
    private ReviewWrongViewModel viewModel;

    public ReviewWrongFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S04TestReviewWrongFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(ReviewWrongViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
