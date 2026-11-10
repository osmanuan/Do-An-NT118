package com.doan.studyy.features.group.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.databinding.S05GroupMembersFragmentBinding;
import com.doan.studyy.features.group.viewmodel.MembersViewModel;

public class MembersFragment extends GroupFragment {

    private S05GroupMembersFragmentBinding binding;
    private MembersViewModel viewModel;

    public MembersFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S05GroupMembersFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(MembersViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
