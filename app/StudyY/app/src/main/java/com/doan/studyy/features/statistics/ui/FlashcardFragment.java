package com.doan.studyy.features.statistics.ui;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.databinding.S10StatisticsFlashcardFragmentBinding;

import android.os.Bundle;
import android.view.View;
import android.content.Intent;

import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public final class FlashcardFragment extends StatisticsFragment {

    private S10StatisticsFlashcardFragmentBinding binding;

    public FlashcardFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding = S10StatisticsFlashcardFragmentBinding.bind(view);

        //handle back button to return to the previous statistics screen
        binding.btnBack.setOnClickListener(v -> {
            NavHostFragment.findNavController(this).popBackStack();
        });

        //load dynamic flashcard statistics data into views
        getData();
    }

    //template method to bind dynamic flashcard statistics data to UI views
    //the actual data from ViewModel, chart processing (pc_statistics_flashcard), and list rendering (ll_statistics_flashcard_list) will be handled later
    private void getData() {
        binding.btnStatisticsDatePicker.setText(getSelectedMonthYear());

        //TODO: chart rendering for binding.pcStatisticsFlashcard, dynamic list for binding.llStatisticsFlashcardList, and ViewModel data binding will be implemented later
    }

    //helper method to get selected month/year label from ViewModel (demo template)
    private String getSelectedMonthYear() {
        return "THÁNG 10 / 2026";
    }
}
