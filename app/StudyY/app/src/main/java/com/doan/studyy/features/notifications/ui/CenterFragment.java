package com.doan.studyy.features.notifications.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.databinding.S13NotificationsCenterFragmentBinding;
import com.doan.studyy.features.notifications.viewmodel.CenterViewModel;

public class CenterFragment extends NotificationsFragment {

    private S13NotificationsCenterFragmentBinding binding;
    private CenterViewModel viewModel;

    public CenterFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S13NotificationsCenterFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(CenterViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
