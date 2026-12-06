package com.doan.studyy.features.statistics.ui;

import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.core.network.Resource;
import com.doan.studyy.data.model.StudyStatistics;
import com.doan.studyy.databinding.S10StatisticsTestFragmentBinding;
import com.doan.studyy.features.statistics.viewmodel.DistributionViewModel;
import com.doan.studyy.features.statistics.viewmodel.TotalTimeViewModel;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;

import java.util.ArrayList;
import java.util.List;

/** Thống kê luyện đề trong tháng: thời gian luyện đề so với các hoạt động khác. */
public final class TestFragment extends StatisticsFragment {

    private static final int COLOR_TEST = Color.parseColor("#0E5EB7");
    private static final int COLOR_OTHER = Color.parseColor("#D5DDEE");

    private S10StatisticsTestFragmentBinding binding;
    private DistributionViewModel viewModel;

    public TestFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S10StatisticsTestFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(DistributionViewModel.class);

        binding.btnBack.setOnClickListener(v ->
                NavHostFragment.findNavController(this).popBackStack());
        binding.btnStatisticsPrevMonth.setOnClickListener(v -> viewModel.previousMonth());
        binding.btnStatisticsNextMonth.setOnClickListener(v -> viewModel.nextMonth());
        binding.btnStatisticsDatePicker.setOnClickListener(v -> viewModel.resetToCurrentMonth());

        PieChart chart = binding.pcStatisticsTest;
        chart.getDescription().setEnabled(false);
        chart.getLegend().setEnabled(false);
        chart.setTouchEnabled(false);
        chart.setHoleRadius(62f);
        chart.setDrawEntryLabels(false);
        chart.setNoDataText("");

        viewModel.getSelectedDate().observe(getViewLifecycleOwner(), date ->
                binding.btnStatisticsDatePicker.setText(date));
        viewModel.getState().observe(getViewLifecycleOwner(), this::show);
        viewModel.getError().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                Toast.makeText(requireContext(), error.getUserMessage(), Toast.LENGTH_LONG).show();
                viewModel.clearError();
            }
        });

        viewModel.load();
    }

    private void show(@Nullable Resource<StudyStatistics> resource) {
        if (binding == null || resource == null || !resource.isSuccess()
                || resource.getData() == null) {
            return;
        }
        StudyStatistics s = resource.getData();
        long test = s.getMonthTestSeconds();
        long total = s.getMonthTotalSeconds();
        long other = Math.max(0L, total - test);

        List<PieEntry> entries = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        if (test > 0L) {
            entries.add(new PieEntry(test, "Luyện đề"));
            colors.add(COLOR_TEST);
        }
        if (other > 0L) {
            entries.add(new PieEntry(other, "Hoạt động khác"));
            colors.add(COLOR_OTHER);
        }
        PieChart chart = binding.pcStatisticsTest;
        if (entries.isEmpty()) {
            chart.clear();
        } else {
            PieDataSet set = new PieDataSet(entries, "");
            set.setColors(colors);
            set.setDrawValues(false);
            chart.setData(new PieData(set));
        }
        chart.invalidate();

        binding.llStatisticsTestList.removeAllViews();
        addRow("Thời gian luyện đề", TotalTimeViewModel.format(test), COLOR_TEST);
        addRow("Hoạt động khác", TotalTimeViewModel.format(other), COLOR_OTHER);
        int percent = total > 0L ? Math.round(test * 100f / total) : 0;
        addRow("Tỉ lệ luyện đề", percent + "%", COLOR_TEST);
        addRow("Hôm nay", TotalTimeViewModel.format(s.getTodayTestSeconds()), COLOR_TEST);
    }

    private void addRow(@NonNull String name, @NonNull String value, int color) {
        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int pad = dp(8);
        row.setPadding(0, pad, 0, pad);

        View dot = new View(requireContext());
        dot.setBackgroundColor(color);
        LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(dp(10), dp(10));
        dotParams.setMarginEnd(dp(10));
        row.addView(dot, dotParams);

        TextView label = new TextView(requireContext());
        label.setText(name);
        label.setTextColor(Color.parseColor("#17213B"));
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        row.addView(label, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView v = new TextView(requireContext());
        v.setText(value);
        v.setTextColor(Color.parseColor("#17213B"));
        v.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        v.setTypeface(v.getTypeface(), Typeface.BOLD);
        row.addView(v);

        binding.llStatisticsTestList.addView(row);
    }

    private int dp(int value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics()));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
