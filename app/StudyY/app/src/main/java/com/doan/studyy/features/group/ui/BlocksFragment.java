package com.doan.studyy.features.group.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.databinding.S05GroupBlocksFragmentBinding;
import com.doan.studyy.features.group.viewmodel.BlocksViewModel;

public class BlocksFragment extends GroupFragment {

    private S05GroupBlocksFragmentBinding binding;
    private BlocksViewModel viewModel;

    public BlocksFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S05GroupBlocksFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(BlocksViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
