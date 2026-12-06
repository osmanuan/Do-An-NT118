package com.doan.studyy.features.home.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.utils.GoalLabels;
import com.doan.studyy.data.model.StudyGoal;
import com.doan.studyy.databinding.S02HomeFragmentBinding;
import com.doan.studyy.features.home.viewmodel.HomeViewModel;
import com.doan.studyy.features.mission.ui.GoalsSheetFragment;

import java.util.List;

public class HomeFragment extends BaseScreenFragment {

    private S02HomeFragmentBinding binding;

    /**
     * Giữ lại ViewModel để {@link #onResume()} tải lại số liệu.
     *
     * <p>Trước đây đây là biến cục bộ và ViewModel chỉ tải số liệu một lần
     * trong constructor. Hệ quả: học xong một phiên ngoài app, bấm "Hoàn tất"
     * quay về Trang chủ thì đồng hồ vẫn đứng ở con số của lần mở app trước —
     * người dùng thấy thời gian vừa học biến mất.
     */
    private HomeViewModel homeViewModel;

    public HomeFragment() {
    }

    // Initialize UI, ViewModel, and observe LiveData directly
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S02HomeFragmentBinding.bind(view);
        homeViewModel = new ViewModelProvider(this).get(HomeViewModel.class);

        // Observe today study timer
        homeViewModel.getTodayTimer().observe(getViewLifecycleOwner(), timer ->
                binding.tvHomeTodayTimer.setText(timer));

        // Observe today study goal
        // Chỉ hiện khi người dùng đã đặt mục tiêu thời gian tự học.
        homeViewModel.getTodayGoal().observe(getViewLifecycleOwner(), goal -> {
            boolean has = goal != null && !goal.isEmpty();
            binding.tvHomeTodayGoal.setVisibility(has ? View.VISIBLE : View.GONE);
            if (has) {
                binding.tvHomeTodayGoal.setText(goal);
            }
        });

        homeViewModel.getOtherGoals().observe(getViewLifecycleOwner(), this::showOtherGoals);

        // "Mục tiêu" mở ngăn kéo nổi trên app; đóng ngăn kéo thì tải lại số liệu.
        binding.btnHomeGoals.setOnClickListener(v -> GoalsSheetFragment.show(this));
        getChildFragmentManager().setFragmentResultListener(
                GoalsSheetFragment.RESULT_KEY, getViewLifecycleOwner(),
                (key, result) -> homeViewModel.loadGoals());

        // Observe average study timer
        homeViewModel.getAverageTimer().observe(getViewLifecycleOwner(), averageTimer ->
                binding.tvHomeAverageTimeValue.setText(averageTimer));

        // Observe greeting subtitle
        homeViewModel.getSubtitle().observe(getViewLifecycleOwner(), subtitle ->
                binding.tvHomeSubtitle.setText(subtitle));

        // Observe user avatar initials
        homeViewModel.getAvatar().observe(getViewLifecycleOwner(), avatar ->
                binding.btnHomeAvatar.tvAuthAvatarInitials.setText(avatar));

        observeUpcomingEvent(homeViewModel);
    }

    /**
     * Tải lại số liệu mỗi lần quay lại Trang chủ.
     *
     * <p>Đặt ở {@code onResume} chứ không phải {@code onViewCreated} vì
     * fragment có thể được giữ nguyên trong back stack: học xong một phiên
     * ngoài app rồi bấm "Hoàn tất", Trang chủ hiện lại từ back stack nên
     * {@code onViewCreated} không chạy lần nữa. Không tải lại thì đồng hồ đứng
     * ở con số của lần mở app trước và người dùng tưởng thời gian vừa học bị
     * mất.
     *
     * <p>Không kiểm tra {@code getViewLifecycleOwner()}: {@code onResume} chỉ
     * chạy khi view đã được tạo và chưa bị huỷ, nên binding còn hợp lệ.
     */
    @Override
    public void onResume() {
        super.onResume();
        if (homeViewModel != null) {
            homeViewModel.loadStatistics();
            homeViewModel.loadGoals();
        }
    }

    /** Mỗi mục tiêu khác (flashcard, luyện đề, ...) là một dòng + thanh tiến độ; chạm để mở ngăn kéo Mục tiêu. */
    private void showOtherGoals(@Nullable List<StudyGoal> goals) {
        LinearLayout box = binding.llHomeGoals;
        box.removeAllViews();
        boolean has = goals != null && !goals.isEmpty();
        box.setVisibility(has ? View.VISIBLE : View.GONE);
        binding.tvHomeGoalsSectionTitle.setVisibility(has ? View.VISIBLE : View.GONE);
        if (!has) {
            return;
        }
        int pad = dp(10);
        int gap = dp(6);
        for (StudyGoal goal : goals) {
            LinearLayout row = new LinearLayout(requireContext());
            row.setOrientation(LinearLayout.VERTICAL);
            row.setBackgroundResource(R.drawable.bg_rectangle_14radius_white_stroke_gray_e4);
            row.setPadding(pad, pad, pad, pad);
            row.setClickable(true);
            row.setOnClickListener(v -> GoalsSheetFragment.show(this));

            TextView text = new TextView(requireContext());
            text.setText(GoalLabels.describe(goal));
            text.setTextColor(0xFF18233C);
            row.addView(text);

            ProgressBar bar = new ProgressBar(
                    requireContext(), null, android.R.attr.progressBarStyleHorizontal);
            bar.setMax(100);
            bar.setProgress(goal.getProgressPercent());
            row.addView(bar);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = gap;
            box.addView(row, lp);
        }
    }

    /**
     * Đổ sự kiện sắp diễn ra vào card "Sắp diễn ra".
     *
     * <p>Card này là một {@code <include>} của {@code s06_calendar_event_item},
     * nên view con nằm trong cùng cây view nhưng phải tìm qua
     * {@code findViewById} — binding chỉ sinh trường cho {@code <include>} có id,
     * còn hai TextView bên trong thì không.
     *
     * <p>Không có sự kiện nào thì ẩn cả cụm tiêu đề "Sắp diễn ra" lẫn card, thay
     * vì để lại một khung trắng không giải thích.
     */
    private void observeUpcomingEvent(@NonNull HomeViewModel viewModel) {

        // <include> có id nên View Binding sinh sẵn một binding con cho nó —
        // dùng thẳng binding đó thay vì tự findViewById cho hai TextView.
        final View card = binding.incHomeUpcomingEvent.getRoot();
        final TextView title = binding.incHomeUpcomingEvent.tvCalendarEventTitle;
        final TextView time = binding.incHomeUpcomingEvent.tvCalendarEventTime;

        viewModel.getUpcomingTitle().observe(getViewLifecycleOwner(), value -> {

            boolean hasEvent = value != null && !value.trim().isEmpty();

            card.setVisibility(hasEvent ? View.VISIBLE : View.GONE);

            // Tiêu đề mục "Sắp diễn ra" phải ẩn theo: để lại một tiêu đề trống
            // bên dưới là một khoảng trắng không có gì giải thích.
            binding.tvHomeUpcomingSectionTitle.setVisibility(
                    hasEvent ? View.VISIBLE : View.GONE);

            if (hasEvent) {
                title.setText(value);
            }
        });

        viewModel.getUpcomingTime().observe(getViewLifecycleOwner(), value -> {
            if (value != null) {
                time.setText(value);
            }
        });

        viewModel.loadUpcoming(requireContext().getApplicationContext());
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    // Clear view binding reference when view is destroyed
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}