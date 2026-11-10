package com.doan.studyy.features.calendar.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.R;
import com.doan.studyy.databinding.S06CalendarAdjustFragmentBinding;
import com.doan.studyy.features.calendar.viewmodel.AdjustViewModel;

public class AdjustFragment extends CalendarFragment {

    private S06CalendarAdjustFragmentBinding binding;
    private AdjustViewModel viewModel;

    public AdjustFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S06CalendarAdjustFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(AdjustViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
