package com.doan.studyy.features.home.ui;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.databinding.S02HomeFragmentBinding;
import com.doan.studyy.features.home.viewmodel.HomeViewModel;

public class HomeFragment extends BaseScreenFragment {

    private S02HomeFragmentBinding binding;

    public HomeFragment() {
    }

    // Initialize UI, ViewModel, and observe LiveData directly
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S02HomeFragmentBinding.bind(view);
        HomeViewModel homeViewModel = new ViewModelProvider(this).get(HomeViewModel.class);

        // Observe today study timer
        homeViewModel.getTodayTimer().observe(getViewLifecycleOwner(), timer ->
                binding.tvHomeTodayTimer.setText(timer));

        // Observe today study goal
        homeViewModel.getTodayGoal().observe(getViewLifecycleOwner(), goal ->
                binding.tvHomeTodayGoal.setText(goal));

        // Observe average study timer
        homeViewModel.getAverageTimer().observe(getViewLifecycleOwner(), averageTimer ->
                binding.tvHomeAverageTimeValue.setText(averageTimer));

        // Observe greeting subtitle
        homeViewModel.getSubtitle().observe(getViewLifecycleOwner(), subtitle ->
                binding.tvHomeSubtitle.setText(subtitle));

        // Observe user avatar initials
        homeViewModel.getAvatar().observe(getViewLifecycleOwner(), avatar ->
                binding.btnHomeAvatar.setText(avatar));

        // Observe user avatar URL
        homeViewModel.getAvatarUrl().observe(getViewLifecycleOwner(), url -> {
            if (url != null && !url.isEmpty()) {
                binding.ivHomeAvatarImage.setImageURI(Uri.parse(url));
                binding.ivHomeAvatarImage.setVisibility(View.VISIBLE);
                binding.btnHomeAvatar.setVisibility(View.GONE);
            } else {
                binding.ivHomeAvatarImage.setVisibility(View.GONE);
                binding.btnHomeAvatar.setVisibility(View.VISIBLE);
            }
        });
    }

    // Clear view binding reference when view is destroyed
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
