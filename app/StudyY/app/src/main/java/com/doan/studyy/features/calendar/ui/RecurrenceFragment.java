package com.doan.studyy.features.calendar.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.R;
import com.doan.studyy.databinding.S06CalendarRecurrenceFragmentBinding;
import com.doan.studyy.features.calendar.viewmodel.RecurrenceViewModel;

public class RecurrenceFragment extends CalendarFragment {

    private S06CalendarRecurrenceFragmentBinding binding;
    private RecurrenceViewModel viewModel;

    public RecurrenceFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S06CalendarRecurrenceFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(RecurrenceViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
