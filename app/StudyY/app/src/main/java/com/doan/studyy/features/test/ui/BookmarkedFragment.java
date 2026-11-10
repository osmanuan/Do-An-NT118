package com.doan.studyy.features.test.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.databinding.S04TestBookmarkedFragmentBinding;
import com.doan.studyy.features.test.viewmodel.BookmarkedViewModel;

public class BookmarkedFragment extends TestFragment {

    private S04TestBookmarkedFragmentBinding binding;
    private BookmarkedViewModel viewModel;

    public BookmarkedFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S04TestBookmarkedFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(BookmarkedViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
