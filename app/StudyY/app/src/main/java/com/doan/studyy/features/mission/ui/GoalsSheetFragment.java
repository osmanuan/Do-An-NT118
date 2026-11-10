package com.doan.studyy.features.mission.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.databinding.S07MissionGoalsSheetBinding;
import com.doan.studyy.features.mission.viewmodel.GoalsSheetViewModel;

public class GoalsSheetFragment extends MissionFragment {

    private S07MissionGoalsSheetBinding binding;
    private GoalsSheetViewModel viewModel;

    public GoalsSheetFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S07MissionGoalsSheetBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(GoalsSheetViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
