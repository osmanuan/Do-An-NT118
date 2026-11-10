package com.doan.studyy.features.statistics.ui;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.databinding.S10StatisticsRankingFragmentBinding;

import android.os.Bundle;
import android.view.View;
import android.content.Intent;

import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public final class RankingFragment extends StatisticsFragment {

    private S10StatisticsRankingFragmentBinding binding;

    public RankingFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding = S10StatisticsRankingFragmentBinding.bind(view);

        //handle back button to return to the previous statistics screen
        binding.btnBack.setOnClickListener(v -> {
            NavHostFragment.findNavController(this).popBackStack();
        });

        //load dynamic weekly group ranking data into views
        getData();
    }

    //template method to bind dynamic weekly group ranking data to UI views
    //the actual data from ViewModel and ranking list rendering (ll_statistics_ranking_list) will be handled later
    private void getData() {
        binding.btnStatisticsWeekPicker.setText(getSelectedWeek());
        binding.tvStatisticsGroupAverageTime.setText(getGroupAverageTime());

        //TODO: dynamic ranking list for binding.llStatisticsRankingList and ViewModel data binding will be implemented later
    }

    //helper method to get selected week/month/year label from ViewModel (demo template)
    private String getSelectedWeek() {
        return "TUẦN 2 - THÁNG 10 / 2026";
    }

    //helper method to get group average study time from ViewModel (demo template)
    private String getGroupAverageTime() {
        return "1h 34p / ngày";
    }
}
