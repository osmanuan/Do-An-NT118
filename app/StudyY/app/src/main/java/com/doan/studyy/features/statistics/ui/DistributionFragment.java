package com.doan.studyy.features.statistics.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.databinding.S10StatisticsDistributionFragmentBinding;
import com.doan.studyy.features.statistics.viewmodel.DistributionViewModel;

public final class DistributionFragment extends StatisticsFragment {

    private S10StatisticsDistributionFragmentBinding binding;
    private DistributionViewModel distributionViewModel;

    public DistributionFragment() {
    }

    // Initialize UI, ViewModel, listeners, and observe LiveData directly
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S10StatisticsDistributionFragmentBinding.bind(view);
        distributionViewModel = new ViewModelProvider(this).get(DistributionViewModel.class);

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
        distributionViewModel.getSelectedDate().observe(getViewLifecycleOwner(), date -> {
            binding.btnStatisticsDatePicker.setText(date);
        });

        // Observe total chart duration
        distributionViewModel.getChartDuration().observe(getViewLifecycleOwner(), duration -> {
            binding.tvStatisticsChartDuration.setText(duration);
        });

        // Observe flashcard study duration
        distributionViewModel.getFlashcardDuration().observe(getViewLifecycleOwner(), duration -> {
            binding.tvStatisticsFlashcardDuration.setText(duration);
        });

        // Observe test practice duration
        distributionViewModel.getTestDuration().observe(getViewLifecycleOwner(), duration -> {
            binding.tvStatisticsTestDuration.setText(duration);
        });

        // Observe group study duration
        distributionViewModel.getGroupDuration().observe(getViewLifecycleOwner(), duration -> {
            binding.tvStatisticsGroupDuration.setText(duration);
        });

        // Observe outside self-study duration
        distributionViewModel.getOutsideDuration().observe(getViewLifecycleOwner(), duration -> {
            binding.tvStatisticsOutsideDuration.setText(duration);
        });
    }

    // Clear view binding reference when view is destroyed
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}