package com.doan.studyy.features.state.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.databinding.S09StateMembersFragmentBinding;
import com.doan.studyy.features.state.viewmodel.MembersViewModel;

public class MembersFragment extends StateFragment {

    private S09StateMembersFragmentBinding binding;
    private MembersViewModel viewModel;

    public MembersFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S09StateMembersFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(MembersViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
