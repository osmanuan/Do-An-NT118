package com.doan.studyy.features.flashcard.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.databinding.S03FlashcardFrontFragmentBinding;
import com.doan.studyy.features.flashcard.viewmodel.FrontViewModel;

public class FrontFragment extends FlashcardFragment {

    private S03FlashcardFrontFragmentBinding binding;
    private FrontViewModel viewModel;

    public FrontFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S03FlashcardFrontFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(FrontViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
