package com.doan.studyy.features.flashcard.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.databinding.S03FlashcardCreateFragmentBinding;
import com.doan.studyy.features.flashcard.viewmodel.CreateViewModel;

public class CreateFragment extends FlashcardFragment {

    private S03FlashcardCreateFragmentBinding binding;
    private CreateViewModel viewModel;

    public CreateFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S03FlashcardCreateFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(CreateViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
