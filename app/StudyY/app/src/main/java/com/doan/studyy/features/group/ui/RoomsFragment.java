package com.doan.studyy.features.group.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.databinding.S05GroupRoomsFragmentBinding;
import com.doan.studyy.features.group.viewmodel.RoomsViewModel;

public class RoomsFragment extends GroupFragment {

    private S05GroupRoomsFragmentBinding binding;
    private RoomsViewModel viewModel;

    public RoomsFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S05GroupRoomsFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(RoomsViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
