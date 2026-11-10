package com.doan.studyy.features.message.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.databinding.S11MessageChatFragmentBinding;
import com.doan.studyy.features.message.viewmodel.ChatViewModel;

public class ChatFragment extends MessageFragment {

    private S11MessageChatFragmentBinding binding;
    private ChatViewModel viewModel;

    public ChatFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S11MessageChatFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(ChatViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
