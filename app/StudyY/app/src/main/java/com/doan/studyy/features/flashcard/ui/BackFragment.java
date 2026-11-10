package com.doan.studyy.features.flashcard.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.databinding.S03FlashcardBackFragmentBinding;
import com.doan.studyy.features.flashcard.viewmodel.BackViewModel;

public class BackFragment extends FlashcardFragment {

    private S03FlashcardBackFragmentBinding binding;
    private BackViewModel viewModel;

    public BackFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S03FlashcardBackFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(BackViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
