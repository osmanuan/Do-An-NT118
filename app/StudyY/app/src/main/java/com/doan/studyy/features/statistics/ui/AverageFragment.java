package com.doan.studyy.features.statistics.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.databinding.S10StatisticsAverageFragmentBinding;
import com.doan.studyy.features.statistics.viewmodel.AverageViewModel;

public final class AverageFragment extends StatisticsFragment {

    private S10StatisticsAverageFragmentBinding binding;
    private AverageViewModel averageViewModel;

    public AverageFragment() {
    }

    // Initialize UI, ViewModel, listeners, and observe LiveData directly
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S10StatisticsAverageFragmentBinding.bind(view);
        averageViewModel = new ViewModelProvider(this).get(AverageViewModel.class);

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

        // Observe selected month and year date label
        averageViewModel.getSelectedDate().observe(getViewLifecycleOwner(), date -> {
            binding.btnStatisticsDatePicker.setText(date);
        });

        // Observe daily average study time
        averageViewModel.getDailyAverage().observe(getViewLifecycleOwner(), avg -> {
            binding.tvStatisticsDailyAverage.setText(avg);
        });

        // Observe weekly average study time
        averageViewModel.getWeeklyAverage().observe(getViewLifecycleOwner(), avg -> {
            binding.tvStatisticsWeeklyAverage.setText(avg);
        });
    }

    // Clear view binding reference when view is destroyed
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}