package com.doan.studyy.features.calendar.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.R;
import com.doan.studyy.databinding.S06CalendarCreateEventFragmentBinding;
import com.doan.studyy.features.calendar.viewmodel.CreateEventViewModel;

public class CreateEventFragment extends CalendarFragment {

    private S06CalendarCreateEventFragmentBinding binding;
    private CreateEventViewModel viewModel;

    public CreateEventFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S06CalendarCreateEventFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(CreateEventViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
