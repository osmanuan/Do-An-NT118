package com.doan.studyy.features.calendar.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.R;
import com.doan.studyy.databinding.S06CalendarEventsFragmentBinding;
import com.doan.studyy.features.calendar.viewmodel.EventsViewModel;

public class EventsFragment extends CalendarFragment {

    private S06CalendarEventsFragmentBinding binding;
    private EventsViewModel viewModel;

    public EventsFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S06CalendarEventsFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(EventsViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
