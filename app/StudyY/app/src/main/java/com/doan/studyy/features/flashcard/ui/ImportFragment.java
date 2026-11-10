package com.doan.studyy.features.flashcard.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.databinding.S03FlashcardImportFragmentBinding;
import com.doan.studyy.features.flashcard.viewmodel.ImportViewModel;

public class ImportFragment extends FlashcardFragment {

    private S03FlashcardImportFragmentBinding binding;
    private ImportViewModel viewModel;

    public ImportFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S03FlashcardImportFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(ImportViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
