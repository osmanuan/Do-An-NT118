package com.doan.studyy.features.state.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.databinding.S09StateMemberInfoFragmentBinding;
import com.doan.studyy.features.state.viewmodel.MemberInfoViewModel;

public class MemberInfoFragment extends StateFragment {

    private S09StateMemberInfoFragmentBinding binding;
    private MemberInfoViewModel viewModel;

    public MemberInfoFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S09StateMemberInfoFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(MemberInfoViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
