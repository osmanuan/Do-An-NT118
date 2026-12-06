package com.doan.studyy.features.test.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.databinding.S04TestResultsFragmentBinding;
import com.doan.studyy.features.test.data.model.TestNavArgs;
import com.doan.studyy.features.test.viewmodel.TestResultsViewModel;
import com.doan.studyy.features.test.viewmodel.TestViewModel;

/** Màn "Kết quả": điểm, số câu đúng/sai, thời gian; xem lại câu sai và làm lại đề. */
public final class TestResultsFragment extends BaseScreenFragment {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    private S04TestResultsFragmentBinding binding;
    private TestResultsViewModel viewModel;

    private long testId;
    private long attemptId;
    private boolean fromSubmit;

    public TestResultsFragment() {
    }


    // ==================== VÒNG ĐỜI (LIFECYCLE) ====================
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S04TestResultsFragmentBinding.bind(view);

        viewModel = new ViewModelProvider(
                this,
                new TestViewModel.Factory(requireActivity().getApplication())
        ).get(TestResultsViewModel.class);

        readArguments();

        // ================= Gọi các hàm setup ban đầu =================
        loadResultsBySource();
        displayScorePercentage();
        displayAnswerStats();
        displayDurationStats();
        setupNavigationActions();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // giải phóng view khi fragment bị hủy giao diện để tránh rò rỉ bộ nhớ
        binding = null;
    }

    private void readArguments() {
        Bundle args = getArguments();
        testId = args != null ? args.getLong(TestNavArgs.ARG_TEST_ID, 0L) : 0L;
        attemptId = args != null ? args.getLong(TestNavArgs.ARG_ATTEMPT_ID, 0L) : 0L;
        fromSubmit = args != null && args.getBoolean(TestNavArgs.ARG_FROM_SUBMIT, false);
    }


    // ==================== HIỂN THỊ DỮ LIỆU (DISPLAY DATA) ====================

    // Tải kết quả từ RoomDB và đồng bộ với server nếu có attemptId
    private void loadResultsBySource() {
        viewModel.loadTestResults(testId, attemptId);
    }

    // Observe phần trăm điểm số tổng và hiển thị lên giao diện
    private void displayScorePercentage() {
        viewModel.getScorePercentage().observe(getViewLifecycleOwner(), percentageStr -> {
            if (binding != null) {
                binding.tvTestScorePercentage.setText(percentageStr);
            }
        });
    }

    // Observe chuỗi hiển thị số câu đúng và sai cùng phần trăm
    private void displayAnswerStats() {
        viewModel.getCorrectStats().observe(getViewLifecycleOwner(), correctStr -> {
            if (binding != null) {
                binding.tvTestCorrectCountValue.setText(correctStr);
            }
        });

        viewModel.getIncorrectStats().observe(getViewLifecycleOwner(), incorrectStr -> {
            if (binding != null) {
                binding.tvTestIncorrectCountValue.setText(incorrectStr);
            }
        });
    }

    // Observe chuỗi hiển thị thời gian làm bài đã được chuẩn hóa
    private void displayDurationStats() {
        viewModel.getDurationStats().observe(getViewLifecycleOwner(), durationStr -> {
            if (binding != null) {
                binding.tvTestDurationValue.setText(durationStr);
            }
        });

        // Đề tắt "Hiện kết quả sau khi nộp" thì chỉ xem điểm, không xem lại câu sai.
        viewModel.getShowResults().observe(getViewLifecycleOwner(), show -> {
            if (binding != null) {
                int vis = Boolean.FALSE.equals(show) ? View.GONE : View.VISIBLE;
                binding.btnTestReviewWrong.setVisibility(vis);
            }
        });

        viewModel.getActionError().observe(getViewLifecycleOwner(), message -> {
            if (message != null) {
                viewModel.clearActionError();
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
            }
        });
    }


    // ==================== ĐIỀU HƯỚNG & HÀNH ĐỘNG (NAVIGATION & ACTIONS) ====================

    // Ghi đè các nút hành động để truyền đủ testId & attemptId qua Bundle
    private void setupNavigationActions() {
        binding.btnTestReviewWrong.setOnClickListener(v -> {
            Bundle args = new Bundle();
            args.putLong(TestNavArgs.ARG_TEST_ID, testId);
            args.putLong(TestNavArgs.ARG_ATTEMPT_ID, attemptId);
            NavRoutes.navigate(
                    NavHostFragment.findNavController(this),
                    R.id.cl_test_review_wrong_root,
                    null,
                    args
            );
        });

        // "Làm lại": về màn chi tiết đề (Bắt đầu bộ kiểm tra), chọn bắt đầu lượt mới ở đó.
        binding.btnTestRetakeTest.setOnClickListener(v -> openTestDetails());

        // Back: vừa nộp bài thì về sảnh Luyện đề (không quay lại màn làm bài); mở từ lịch sử thì lùi một màn.
        binding.btnBack.setOnClickListener(v -> goBack());
        requireActivity().getOnBackPressedDispatcher().addCallback(
                getViewLifecycleOwner(),
                new androidx.activity.OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        goBack();
                    }
                }
        );
    }

    private void openTestDetails() {
        androidx.navigation.NavController controller = NavHostFragment.findNavController(this);
        // Đã đi qua màn chi tiết thì quay lại đó (tải lại số lần làm); không thì mở mới.
        if (controller.popBackStack(R.id.cl_test_details_root, false)) {
            return;
        }
        Bundle args = new Bundle();
        args.putLong(TestNavArgs.ARG_TEST_ID, testId);
        args.putBoolean(TestNavArgs.ARG_IS_OWNER, false);
        NavOptions options = new NavOptions.Builder()
                .setPopUpTo(R.id.cl_test_results_root, true)
                .build();
        NavRoutes.navigate(controller, R.id.cl_test_details_root, options, args);
    }

    private void goBack() {
        androidx.navigation.NavController controller = NavHostFragment.findNavController(this);
        if (fromSubmit || !controller.popBackStack()) {
            NavRoutes.navigateToTab(controller, R.id.cl_test_explore_root);
        }
    }
}
