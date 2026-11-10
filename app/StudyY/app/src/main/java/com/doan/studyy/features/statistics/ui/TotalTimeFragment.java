package com.doan.studyy.features.statistics.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.databinding.S10StatisticsTotalTimeFragmentBinding;
import com.doan.studyy.features.statistics.viewmodel.TotalTimeViewModel;

public final class TotalTimeFragment extends StatisticsFragment {

    private S10StatisticsTotalTimeFragmentBinding binding;
    private TotalTimeViewModel totalTimeViewModel;

    public TotalTimeFragment() {
    }

    // Initialize UI, ViewModel, listeners, and observe LiveData directly
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S10StatisticsTotalTimeFragmentBinding.bind(view);
        totalTimeViewModel = new ViewModelProvider(this).get(TotalTimeViewModel.class);

        // Handle back navigation to Home screen
        binding.btnBack.setOnClickListener(v -> {
            boolean popped = NavHostFragment.findNavController(this).popBackStack(R.id.cl_home_root, false);
            if (!popped) {
                NavOptions options = new NavOptions.Builder()
                        .setPopUpTo(R.id.statistics_nav, true)
                        .setLaunchSingleTop(true)
                        .setEnterAnim(R.anim.slide_in_left)
                        .setExitAnim(R.anim.slide_out_right)
                        .setPopEnterAnim(R.anim.slide_in_left)
                        .setPopExitAnim(R.anim.slide_out_right)
                        .build();
                NavHostFragment.findNavController(this).navigate(R.id.home_nav, null, options);
            }
        });

        // Observe today total study time
        totalTimeViewModel.getTodayTotalTime().observe(getViewLifecycleOwner(), time -> {
            binding.tvStatisticsTodayTotalTime.setText(time);
        });

        // Observe daily average study time
        totalTimeViewModel.getDailyAverageTime().observe(getViewLifecycleOwner(), time -> {
            binding.tvStatisticsDailyAverageTime.setText(time);
        });

        // Observe flashcard usage time
        totalTimeViewModel.getFlashcardTime().observe(getViewLifecycleOwner(), time -> {
            binding.tvStatisticsFlashcardTime.setText(time);
        });

        // Observe test practice time
        totalTimeViewModel.getTestTime().observe(getViewLifecycleOwner(), time -> {
            binding.tvStatisticsTestTime.setText(time);
        });

        // Observe group study time
        totalTimeViewModel.getGroupTime().observe(getViewLifecycleOwner(), time -> {
            binding.tvStatisticsGroupTime.setText(time);
        });

        // Observe outside self-study time
        totalTimeViewModel.getOutsideTime().observe(getViewLifecycleOwner(), time -> {
            binding.tvStatisticsOutsideTime.setText(time);
        });
    }

    // Clear view binding reference when view is destroyed
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}