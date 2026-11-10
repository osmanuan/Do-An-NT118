package com.doan.studyy.features.group.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.databinding.S05GroupCreateFragmentBinding;
import com.doan.studyy.features.group.viewmodel.CreateViewModel;

public class CreateFragment extends GroupFragment {

    private S05GroupCreateFragmentBinding binding;
    private CreateViewModel viewModel;

    public CreateFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S05GroupCreateFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(CreateViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
