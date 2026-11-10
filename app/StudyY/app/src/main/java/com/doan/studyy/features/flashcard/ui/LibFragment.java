package com.doan.studyy.features.flashcard.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.databinding.S03FlashcardLibFragmentBinding;
import com.doan.studyy.features.flashcard.viewmodel.LibViewModel;

public class LibFragment extends FlashcardFragment {

    private S03FlashcardLibFragmentBinding binding;
    private LibViewModel viewModel;

    public LibFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S03FlashcardLibFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(LibViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
