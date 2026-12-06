package com.doan.studyy.features.test.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.data.model.TestSummaryRemote;
import com.doan.studyy.databinding.S04TestEditSettingsFragmentBinding;
import com.doan.studyy.features.test.data.model.TestNavArgs;
import com.doan.studyy.features.test.viewmodel.TestEditSettingsViewModel;
import com.doan.studyy.features.test.viewmodel.TestViewModel;

/**
 * Màn hình "Chỉnh sửa cài đặt đề" (module 4).
 */
public final class TestEditSettingsFragment extends BaseScreenFragment {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    private static final int MAX_TITLE_LENGTH = 200;
    private static final int MAX_DESCRIPTION_LENGTH = 2000;

    private S04TestEditSettingsFragmentBinding binding;
    private TestEditSettingsViewModel viewModel;
    private long testId = 0L;
    private boolean userModifiedFields = false;
    private boolean bindingEditFields = false;

    public TestEditSettingsFragment() {
    }


    // ==================== VÒNG ĐỜI (LIFECYCLE) ====================
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S04TestEditSettingsFragmentBinding.bind(view);

        Bundle args = getArguments();
        testId = args != null ? args.getLong(TestNavArgs.ARG_TEST_ID, 0L) : 0L;

        viewModel = new ViewModelProvider(
                this,
                new TestViewModel.Factory(requireActivity().getApplication())
        ).get(TestEditSettingsViewModel.class);

        // ================= Gọi các hàm setup ban đầu =================
        userModifiedFields = false;
        bindingEditFields = false;
        setupEditTracking();
        displayTestEditData();
        setupSaveAndPublishActions();
        setupDeleteLongPress();
        setupEditQuestions();

        viewModel.loadTestEditData(testId);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // giải phóng view khi fragment bị hủy giao diện để tránh rò rỉ bộ nhớ
        binding = null;
    }


    // ==================== HIỂN THỊ DỮ LIỆU (DISPLAY DATA) ====================

    // Hiển thị thông tin cài đặt hiện tại của bài kiểm tra lên giao diện
    private void displayTestEditData() {
        viewModel.getTestEditData().observe(getViewLifecycleOwner(), data -> {
            if (data != null && binding != null) {
                if (!userModifiedFields) {
                    bindingEditFields = true;
                    try {
                        binding.etTestTestComputerTest.setText(data.getTitle());
                        binding.etTestTestDurationValue.setText(
                                data.getDuration() > 0 ? String.valueOf(data.getDuration()) : ""
                        );
                        binding.etTestTestGroupReview.setText(data.getDescription());
                        binding.swTestShuffleQuestions.setChecked(data.isShuffleQuestions());
                        binding.swTestShuffleAnswers.setChecked(data.isShuffleAnswers());
                        binding.swTestShowResults.setChecked(data.isShowResults());
                    } finally {
                        bindingEditFields = false;
                    }
                }
                binding.tvTestRouterFunction.setText(
                        !TextUtils.isEmpty(data.getFirstQuestionTitle())
                                ? data.getFirstQuestionTitle()
                                : "Chưa có câu hỏi"
                );
                boolean isPublished = TestSummaryRemote.PUBLISHED.equals(data.getStatus());
                String statusSuffix = isPublished ? "Đã xuất bản" : "Đã lưu bản nháp";
                binding.tvTestDraftQuestions.setText(data.getQuestionCount() + " câu hỏi · " + statusSuffix);
            }
        });

        viewModel.getActionLoading().observe(getViewLifecycleOwner(), isLoading -> {
            if (binding != null) {
                boolean enabled = !Boolean.TRUE.equals(isLoading);
                binding.btnTestSave.setEnabled(enabled);
                binding.btnTestPublishTest.setEnabled(enabled);
            }
        });

        viewModel.getActionError().observe(getViewLifecycleOwner(), message -> {
            if (message != null && !message.isEmpty()) {
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                viewModel.clearActionError();
            }
        });

        viewModel.getSaveSuccessEvent().observe(getViewLifecycleOwner(), saved -> {
            if (Boolean.TRUE.equals(saved)) {
                viewModel.clearSaveSuccessEvent();
                Toast.makeText(requireContext(), "Đã lưu thay đổi", Toast.LENGTH_SHORT).show();
                NavHostFragment.findNavController(this).popBackStack();
            }
        });

        viewModel.getPublishSuccessEvent().observe(getViewLifecycleOwner(), published -> {
            if (published != null) {
                viewModel.clearPublishSuccessEvent();
                Toast.makeText(requireContext(), "Xuất bản thành công", Toast.LENGTH_SHORT).show();
                Bundle navArgs = new Bundle();
                navArgs.putLong(TestNavArgs.ARG_TEST_ID, published.getId() > 0 ? published.getId() : testId);
                navArgs.putBoolean(TestNavArgs.ARG_IS_OWNER, true);
                navArgs.putString(TestNavArgs.ARG_TEST_STATUS, TestSummaryRemote.PUBLISHED);
                NavRoutes.navigate(
                        NavHostFragment.findNavController(this),
                        R.id.cl_test_details_root,
                        null,
                        navArgs
                );
            }
        });

        viewModel.getDeleteSuccessEvent().observe(getViewLifecycleOwner(), deleted -> {
            if (Boolean.TRUE.equals(deleted)) {
                viewModel.clearDeleteSuccessEvent();
                Toast.makeText(requireContext(), "Đã xóa bài kiểm tra", Toast.LENGTH_SHORT).show();
                NavController controller = NavHostFragment.findNavController(this);
                if (!controller.popBackStack(R.id.cl_test_my_tests_root, false)
                        && !controller.popBackStack(R.id.cl_test_explore_root, false)) {
                    controller.popBackStack();
                }
            }
        });
    }


    // ==================== TƯƠNG TÁC NGƯỜI DÙNG (USER INTERACTION) ====================

    // Theo dõi khi người dùng bắt đầu chỉnh sửa để dữ liệu đồng bộ từ server không ghi đè lên nội dung đang nhập
    private void setupEditTracking() {
        TextWatcher editWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (!bindingEditFields) {
                    userModifiedFields = true;
                }
            }
        };
        binding.etTestTestComputerTest.addTextChangedListener(editWatcher);
        binding.etTestTestDurationValue.addTextChangedListener(editWatcher);
        binding.etTestTestGroupReview.addTextChangedListener(editWatcher);

        binding.swTestShuffleQuestions.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (!bindingEditFields) {
                userModifiedFields = true;
            }
        });
        binding.swTestShuffleAnswers.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (!bindingEditFields) {
                userModifiedFields = true;
            }
        });
        binding.swTestShowResults.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (!bindingEditFields) {
                userModifiedFields = true;
            }
        });
    }

    // Mở màn "Sửa câu hỏi" (danh sách + tìm kiếm + sửa/xóa)
    private void setupEditQuestions() {
        binding.btnTestEditQuestions.setOnClickListener(v -> {
            if (testId <= 0L) {
                return;
            }
            Bundle args = new Bundle();
            args.putLong(TestNavArgs.ARG_TEST_ID, testId);
            NavRoutes.navigate(
                    NavHostFragment.findNavController(this),
                    R.id.cl_test_edit_questions_root,
                    null,
                    args
            );
        });
    }

    // Nhấn giữ trạng thái bản nháp để xác nhận xóa bài kiểm tra khỏi server và RoomDB
    private void setupDeleteLongPress() {
        binding.tvTestDraftQuestions.setOnLongClickListener(v -> {
            if (testId <= 0L || !isAdded()) {
                return false;
            }
            new AlertDialog.Builder(requireContext())
                    .setTitle("Xóa bài kiểm tra?")
                    .setMessage("Bài kiểm tra này sẽ bị xóa khỏi hệ thống. Bạn có chắc muốn tiếp tục?")
                    .setPositiveButton("Xóa", (dialog, which) -> viewModel.deleteTest(testId))
                    .setNegativeButton("Hủy", null)
                    .show();
            return true;
        });
    }


    // ==================== LƯU & ĐIỀU HƯỚNG (SAVE & NAVIGATION) ====================

    // Ghi đè route tĩnh của BaseScreenFragment để lưu PATCH hoặc xuất bản (POST /publish)
    private void setupSaveAndPublishActions() {
        binding.btnTestSave.setOnClickListener(v -> {
            if (!validateInputs()) {
                return;
            }
            String title = binding.etTestTestComputerTest.getText().toString().trim();
            String duration = binding.etTestTestDurationValue.getText().toString().trim();
            String description = binding.etTestTestGroupReview.getText().toString().trim();
            String firstQuestion = binding.tvTestRouterFunction.getText().toString().trim();
            boolean isShuffleQuestions = binding.swTestShuffleQuestions.isChecked();
            boolean isShuffleAnswers = binding.swTestShuffleAnswers.isChecked();
            boolean isShowResults = binding.swTestShowResults.isChecked();

            viewModel.saveSettings(
                    testId,
                    title,
                    duration,
                    description,
                    firstQuestion,
                    isShuffleQuestions,
                    isShuffleAnswers,
                    isShowResults
            );
        });

        binding.btnTestPublishTest.setOnClickListener(v -> {
            if (!validateInputs()) {
                return;
            }
            String title = binding.etTestTestComputerTest.getText().toString().trim();
            String duration = binding.etTestTestDurationValue.getText().toString().trim();
            String description = binding.etTestTestGroupReview.getText().toString().trim();
            viewModel.publishTest(
                    testId,
                    title,
                    duration,
                    description,
                    binding.swTestShuffleQuestions.isChecked(),
                    binding.swTestShuffleAnswers.isChecked(),
                    binding.swTestShowResults.isChecked()
            );
        });
    }

    private boolean validateInputs() {
        if (binding == null) {
            return false;
        }
        String title = binding.etTestTestComputerTest.getText().toString().trim();
        String durationStr = binding.etTestTestDurationValue.getText().toString().trim();
        String description = binding.etTestTestGroupReview.getText().toString().trim();

        if (TextUtils.isEmpty(title) || TextUtils.isEmpty(durationStr) || TextUtils.isEmpty(description)) {
            Toast.makeText(requireContext(), "Vui lòng nhập đầy đủ thông tin", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (title.length() > MAX_TITLE_LENGTH) {
            Toast.makeText(requireContext(), "Tên bộ kiểm tra tối đa 200 ký tự", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (description.length() > MAX_DESCRIPTION_LENGTH) {
            Toast.makeText(requireContext(), "Mô tả tối đa 2000 ký tự", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (!durationStr.matches("\\d+")) {
            Toast.makeText(requireContext(), "Thời gian chỉ được chứa số", Toast.LENGTH_SHORT).show();
            return false;
        }
        int minutes;
        try {
            minutes = Integer.parseInt(durationStr);
        } catch (NumberFormatException e) {
            minutes = 0;
        }
        if (minutes <= 0) {
            Toast.makeText(requireContext(), "Thời gian làm bài phải lớn hơn 0 phút", Toast.LENGTH_SHORT).show();
            return false;
        }
        return true;
    }
}
