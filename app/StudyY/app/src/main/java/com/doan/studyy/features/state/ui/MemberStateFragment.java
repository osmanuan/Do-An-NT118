package com.doan.studyy.features.state.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.databinding.S09StateMemberStateFragmentBinding;
import com.doan.studyy.features.state.viewmodel.MemberStateViewModel;

public class MemberStateFragment extends StateFragment {

    private S09StateMemberStateFragmentBinding binding;
    private MemberStateViewModel viewModel;

    public MemberStateFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S09StateMemberStateFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(MemberStateViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
