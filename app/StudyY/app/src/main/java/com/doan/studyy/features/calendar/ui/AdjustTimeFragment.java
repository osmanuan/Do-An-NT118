package com.doan.studyy.features.calendar.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.R;
import com.doan.studyy.databinding.S06CalendarAdjustTimeFragmentBinding;
import com.doan.studyy.features.calendar.viewmodel.AdjustTimeViewModel;

public class AdjustTimeFragment extends CalendarFragment {

    private S06CalendarAdjustTimeFragmentBinding binding;
    private AdjustTimeViewModel viewModel;

    public AdjustTimeFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S06CalendarAdjustTimeFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(AdjustTimeViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
