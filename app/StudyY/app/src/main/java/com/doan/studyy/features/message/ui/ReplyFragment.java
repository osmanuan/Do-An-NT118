package com.doan.studyy.features.message.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.databinding.S11MessageReplyFragmentBinding;
import com.doan.studyy.features.message.viewmodel.ReplyViewModel;

public class ReplyFragment extends MessageFragment {

    private S11MessageReplyFragmentBinding binding;
    private ReplyViewModel viewModel;

    public ReplyFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S11MessageReplyFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(ReplyViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
