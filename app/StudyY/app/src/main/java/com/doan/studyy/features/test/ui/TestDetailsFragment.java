package com.doan.studyy.features.test.ui;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.data.model.TestSummaryRemote;
import com.doan.studyy.data.local.db.StudyYDb;
import com.doan.studyy.databinding.S04TestDetailsFragmentBinding;
import com.doan.studyy.features.test.data.model.TestDetails;
import com.doan.studyy.features.test.data.model.TestNavArgs;
import com.doan.studyy.features.test.viewmodel.TestDetailsViewModel;
import com.doan.studyy.features.test.viewmodel.TestViewModel;

import java.util.List;

/** Màn chi tiết đề: hiện thông tin đề đã chọn, xuất bản nháp và mở lượt làm bài. */
public final class TestDetailsFragment extends BaseScreenFragment {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    private S04TestDetailsFragmentBinding binding;
    private TestDetailsViewModel viewModel;

    private long testId;
    private boolean isOwner;
    private boolean owner;
    private String extrasKey = "";
    private LinearLayout extras;
    @Nullable
    private String statusHint;

    public TestDetailsFragment() {
    }


    // ==================== VÒNG ĐỜI (LIFECYCLE) ====================
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S04TestDetailsFragmentBinding.bind(view);

        viewModel = new ViewModelProvider(
                this,
                new TestViewModel.Factory(requireActivity().getApplication())
        ).get(TestDetailsViewModel.class);

        readArguments();

        // ================= Gọi các hàm setup ban đầu =================
        extras = new LinearLayout(requireContext());
        extras.setOrientation(LinearLayout.VERTICAL);
        binding.llTestTestDetails.addView(extras);
        displayTestDetails();
        displayExtras();
        setupStartTest();

        viewModel.loadTestDetails(testId, isOwner, statusHint);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // giải phóng view khi fragment bị hủy giao diện để tránh rò rỉ bộ nhớ
        extrasKey = ""; // quay lại từ màn kết quả thì tải lại số lần làm
        extras = null;
        binding = null;
    }

    private void readArguments() {
        Bundle args = getArguments();
        testId = args != null ? args.getLong(TestNavArgs.ARG_TEST_ID, 0L) : 0L;
        isOwner = args != null && args.getBoolean(TestNavArgs.ARG_IS_OWNER, false);
        statusHint = args != null ? args.getString(TestNavArgs.ARG_TEST_STATUS) : null;
    }


    // ==================== HIỂN THỊ DỮ LIỆU (DISPLAY DATA) ====================

    // Hiển thị tiêu đề, mô tả chi tiết và trạng thái nút bắt đầu / xuất bản
    private void displayTestDetails() {
        viewModel.getTestDetails().observe(getViewLifecycleOwner(), details -> {
            if (details == null || binding == null) {
                return;
            }
            binding.tvTestTitle.setText(details.getTitle());
            String subject = details.getSubject() != null ? details.getSubject() : "";
            binding.tvTestDescription.setText(
                    details.getQuestionCount() + " câu · " +
                            details.getMinutes() + " phút" +
                            (subject.isEmpty() ? "" : " · " + subject)
            );
            owner = isOwner || details.isOwner();
            String key = details.getStatus() + ":" + details.getQuestionCount();
            if (!key.equals(extrasKey)) {
                extrasKey = key;
                viewModel.loadExtras();
            }
            boolean isDraft = TestSummaryRemote.DRAFT.equalsIgnoreCase(details.getStatus());
            binding.btnTestStart.setText(
                    isDraft ? R.string.tv_test_xuat_ban_bo_kiem_tra : R.string.tv_test_bat_dau_lam
            );
        });

        viewModel.getActionInProgress().observe(getViewLifecycleOwner(), inProgress -> {
            if (binding != null) {
                binding.btnTestStart.setEnabled(!Boolean.TRUE.equals(inProgress));
            }
        });

        viewModel.getPublishSuccess().observe(getViewLifecycleOwner(), published -> {
            if (Boolean.TRUE.equals(published)) {
                viewModel.clearPublishSuccess();
                Toast.makeText(requireContext(), "Xuất bản thành công", Toast.LENGTH_SHORT).show();
            }
        });

        viewModel.getStartAttemptEvent().observe(getViewLifecycleOwner(), attemptId -> {
            if (attemptId == null) {
                return;
            }
            viewModel.clearStartAttemptEvent();
            Bundle args = new Bundle();
            args.putLong(TestNavArgs.ARG_TEST_ID, testId);
            args.putLong(TestNavArgs.ARG_ATTEMPT_ID, attemptId);
            args.putBoolean(TestNavArgs.ARG_RETRY_WRONG, false);
            NavRoutes.navigate(
                    NavHostFragment.findNavController(this),
                    R.id.cl_test_taking_root,
                    null,
                    args
            );
        });

        viewModel.getDeleted().observe(getViewLifecycleOwner(), done -> {
            if (Boolean.TRUE.equals(done)) {
                Toast.makeText(requireContext(), "Đã xóa bài kiểm tra", Toast.LENGTH_SHORT).show();
                NavHostFragment.findNavController(this).popBackStack();
            }
        });

        viewModel.getActionError().observe(getViewLifecycleOwner(), message -> {
            if (message != null) {
                viewModel.clearActionError();
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
            }
        });
    }


    // ==================== CÂU HỎI, LỊCH SỬ LÀM BÀI, SỬA/XÓA ====================

    private void displayExtras() {
        viewModel.getAttempts().observe(getViewLifecycleOwner(), a -> renderExtras());
        viewModel.getTestDetails().observe(getViewLifecycleOwner(), d -> renderExtras());
    }

    private void renderExtras() {
        if (extras == null) {
            return;
        }
        extras.removeAllViews();

        if (owner) {
            LinearLayout actions = new LinearLayout(requireContext());
            actions.setOrientation(LinearLayout.HORIZONTAL);
            actions.addView(actionButton("Sửa thông tin", 0xFF0E5EB7, v -> {
                Bundle args = new Bundle();
                args.putLong(TestNavArgs.ARG_TEST_ID, currentTestId());
                NavRoutes.navigate(NavHostFragment.findNavController(this),
                        R.id.cl_test_edit_settings_root, null, args);
            }));
            actions.addView(actionButton("Xóa đề", 0xFFC62828, v ->
                    new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                            .setTitle("Xóa bài kiểm tra?")
                            .setMessage("Bài kiểm tra và lịch sử làm bài sẽ không còn. Bạn chắc chắn?")
                            .setPositiveButton("Xóa", (d, w) -> viewModel.deleteTest())
                            .setNegativeButton("Hủy", null)
                            .show()));
            extras.addView(actions);
        }

        List<StudyYDb.Result> attempts = viewModel.getAttempts().getValue();
        if (attempts != null && !attempts.isEmpty()) {
            extras.addView(heading("Số lần làm: " + attempts.size()));
            for (int i = 0; i < attempts.size(); i++) {
                StudyYDb.Result r = attempts.get(i);
                int percent = r.totalQuestions > 0
                        ? Math.round(r.corrects * 100f / r.totalQuestions) : 0;
                String when = r.submittedAt == null ? "" : r.submittedAt.replace('T', ' ');
                if (when.length() > 16) {
                    when = when.substring(0, 16);
                }
                TextView row = line("Lần " + (attempts.size() - i) + " · " + r.corrects + "/"
                        + r.totalQuestions + " đúng (" + percent + "%)"
                        + (when.isEmpty() ? "" : " · " + when), 0xFF0E5EB7, true);
                final long attemptId = r.attemptId;
                row.setOnClickListener(v -> {
                    Bundle args = new Bundle();
                    args.putLong(TestNavArgs.ARG_TEST_ID, currentTestId());
                    args.putLong(TestNavArgs.ARG_ATTEMPT_ID, attemptId);
                    NavRoutes.navigate(NavHostFragment.findNavController(this),
                            R.id.cl_test_results_root, null, args);
                });
                extras.addView(row);
            }
        }

    }

    private long currentTestId() {
        TestDetails d = viewModel.getTestDetails().getValue();
        return d != null && d.getTestId() > 0L ? d.getTestId() : testId;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private TextView heading(String text) {
        TextView t = new TextView(requireContext());
        t.setText(text);
        t.setTextColor(0xFF18233C);
        t.setTextSize(15f);
        t.setTypeface(null, Typeface.BOLD);
        t.setPadding(0, dp(20), 0, dp(6));
        t.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return t;
    }

    private TextView line(String text, int color, boolean clickable) {
        TextView t = new TextView(requireContext());
        t.setText(text);
        t.setTextColor(color);
        t.setTextSize(13f);
        t.setPadding(0, dp(8), 0, dp(8));
        t.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        t.setClickable(clickable);
        t.setFocusable(clickable);
        return t;
    }

    private TextView actionButton(String text, int color, View.OnClickListener l) {
        TextView t = line(text, color, true);
        t.setGravity(android.view.Gravity.CENTER);
        t.setTypeface(null, Typeface.BOLD);
        t.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        t.setOnClickListener(l);
        return t;
    }


    // ==================== ĐIỀU HƯỚNG & HÀNH ĐỘNG (NAVIGATION & ACTIONS) ====================

    // Xuất bản bản nháp hoặc khởi tạo lượt làm bài mới rồi chuyển sang màn hình làm bài
    private void setupStartTest() {
        binding.btnTestStart.setOnClickListener(v -> {
            com.doan.studyy.features.test.data.model.TestDetails current =
                    viewModel.getTestDetails().getValue();
            String currentStatus = current != null ? current.getStatus() : statusHint;
            if (TestSummaryRemote.DRAFT.equalsIgnoreCase(currentStatus)) {
                viewModel.publishTest();
            } else {
                viewModel.startNewTestSession();
            }
        });
    }
}
