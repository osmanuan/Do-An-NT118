package com.doan.studyy.features.group.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.databinding.S05GroupDetailsFragmentBinding;
import com.doan.studyy.features.group.viewmodel.DetailsViewModel;

public class DetailsFragment extends GroupFragment {

    private S05GroupDetailsFragmentBinding binding;
    private DetailsViewModel viewModel;

    public DetailsFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S05GroupDetailsFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(DetailsViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
