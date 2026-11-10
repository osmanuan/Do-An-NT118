package com.doan.studyy.features.group.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.databinding.S05GroupJoinPassFragmentBinding;
import com.doan.studyy.features.group.viewmodel.JoinPassViewModel;

public class JoinPassFragment extends GroupFragment {

    private S05GroupJoinPassFragmentBinding binding;
    private JoinPassViewModel viewModel;

    public JoinPassFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S05GroupJoinPassFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(JoinPassViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
