package com.doan.studyy.features.test.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavBackStackEntry;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.data.model.TestSummaryRemote;
import com.doan.studyy.databinding.S04TestSettingsFragmentBinding;
import com.doan.studyy.features.test.data.model.TestNavArgs;
import com.doan.studyy.features.test.data.model.TestSetting;
import com.doan.studyy.features.test.viewmodel.TestSettingsViewModel;
import com.doan.studyy.features.test.viewmodel.TestViewModel;

/**
 * Màn hình "Cài đặt đề" (module 4).
 */
public final class TestSettingsFragment extends BaseScreenFragment {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    private static final int MAX_TITLE_LENGTH = 200;
    private static final int MAX_DESCRIPTION_LENGTH = 2000;

    private S04TestSettingsFragmentBinding binding;
    private TestSettingsViewModel viewModel;

    // Lưu trữ dữ liệu text hiện tại
    private String currentTestName = "";
    private String currentDuration = "";
    private String currentDescription = "";

    // Lưu trữ trạng thái switch hiện tại
    private boolean isShuffleQuestions = false;
    private boolean isShuffleAnswers = false;
    private boolean isShowResults = true;

    public TestSettingsFragment() {
    }


    // ==================== VÒNG ĐỜI (LIFECYCLE) ====================
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S04TestSettingsFragmentBinding.bind(view);

        viewModel = new ViewModelProvider(
                this,
                new TestViewModel.Factory(requireActivity().getApplication())
        ).get(TestSettingsViewModel.class);

        Bundle args = getArguments();
        long bundleTestId = args != null ? args.getLong(TestNavArgs.ARG_TEST_ID, 0L) : 0L;
        viewModel.initTestId(bundleTestId);

        // ================= Gọi các hàm setup ban đầu =================
        setupTextWatchers();
        observeSettingsState();
        setupListeners();

        viewModel.loadStagedInfo();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (viewModel != null) {
            viewModel.loadStagedInfo();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // giải phóng view khi fragment bị hủy giao diện để tránh rò rỉ bộ nhớ
        binding = null;
    }


    // ==================== HIỂN THỊ DỮ LIỆU (DISPLAY DATA) ====================

    private void observeSettingsState() {
        viewModel.getStagedQuestionCount().observe(getViewLifecycleOwner(), count -> {
            if (binding != null) {
                int safeCount = count != null ? count : 0;
                binding.btnTestDraftQuestions2.setText(safeCount + " câu hỏi · Đã lưu bản nháp");
            }
        });

        viewModel.getTestSettingLiveData().observe(getViewLifecycleOwner(), setting -> {
            if (binding == null || setting == null) {
                return;
            }
            if (TextUtils.isEmpty(binding.etTestTestTestNameInput.getText())
                    && !TextUtils.isEmpty(setting.getTestName())) {
                binding.etTestTestTestNameInput.setText(setting.getTestName());
            }
            if (TextUtils.isEmpty(binding.etTestTestNhapDuration.getText())
                    && !TextUtils.isEmpty(setting.getDuration())) {
                binding.etTestTestNhapDuration.setText(setting.getDuration());
            }
            if (TextUtils.isEmpty(binding.etTestTestGroupReview2.getText())
                    && !TextUtils.isEmpty(setting.getDescription())) {
                binding.etTestTestGroupReview2.setText(setting.getDescription());
            }
        });

        viewModel.getSavingState().observe(getViewLifecycleOwner(), saving -> {
            if (binding != null) {
                boolean enabled = !Boolean.TRUE.equals(saving);
                binding.btnTestDraftQuestions2.setEnabled(enabled);
                binding.btnTestPublishTest2.setEnabled(enabled);
            }
        });

        viewModel.getSaveError().observe(getViewLifecycleOwner(), message -> {
            if (message != null && !message.isEmpty()) {
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                viewModel.clearSaveError();
            }
        });

        viewModel.getCreatedTestIdLiveData().observe(getViewLifecycleOwner(), createdId -> {
            if (createdId != null && createdId > 0L) {
                propagateCreatedTestId(createdId);
            }
        });

        viewModel.getNavigationOutcome().observe(getViewLifecycleOwner(), outcome -> {
            if (outcome == null) {
                return;
            }
            viewModel.clearNavigationOutcome();
            propagateCreatedTestId(outcome.testId);
            Toast.makeText(requireContext(), "Đã lưu bản nháp bài kiểm tra", Toast.LENGTH_SHORT).show();
            if (outcome.target == TestSettingsViewModel.TARGET_EDIT_SETTINGS) {
                Bundle navArgs = new Bundle();
                navArgs.putLong(TestNavArgs.ARG_TEST_ID, outcome.testId);
                NavRoutes.navigate(
                        NavHostFragment.findNavController(this),
                        R.id.cl_test_edit_settings_root,
                        null,
                        navArgs
                );
            } else {
                Bundle navArgs = new Bundle();
                navArgs.putLong(TestNavArgs.ARG_TEST_ID, outcome.testId);
                navArgs.putBoolean(TestNavArgs.ARG_IS_OWNER, true);
                navArgs.putString(TestNavArgs.ARG_TEST_STATUS, TestSummaryRemote.DRAFT);
                NavRoutes.navigate(
                        NavHostFragment.findNavController(this),
                        R.id.cl_test_details_root,
                        null,
                        navArgs
                );
            }
        });
    }


    // ==================== TƯƠNG TÁC NGƯỜI DÙNG (USER INTERACTION) ====================

    /**
     * Lắng nghe sự thay đổi text của các EditText
     */
    private void setupTextWatchers() {
        TextWatcher textWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (binding == null) {
                    return;
                }

                if (binding.etTestTestTestNameInput.getText() == s) {
                    currentTestName = s.toString();
                } else if (binding.etTestTestNhapDuration.getText() == s) {
                    currentDuration = s.toString();
                } else if (binding.etTestTestGroupReview2.getText() == s) {
                    currentDescription = s.toString();
                }
            }
        };

        binding.etTestTestTestNameInput.addTextChangedListener(textWatcher);
        binding.etTestTestNhapDuration.addTextChangedListener(textWatcher);
        binding.etTestTestGroupReview2.addTextChangedListener(textWatcher);
    }

    /**
     * Lắng nghe sự kiện click của các nút và switch
     */
    private void setupListeners() {
        binding.swTestShuffleQuestions.setOnCheckedChangeListener(
                (buttonView, isChecked) -> isShuffleQuestions = isChecked
        );
        binding.swTestShuffleAnswers.setOnCheckedChangeListener(
                (buttonView, isChecked) -> isShuffleAnswers = isChecked
        );
        binding.swTestShowResults.setOnCheckedChangeListener(
                (buttonView, isChecked) -> isShowResults = isChecked
        );

        // Ghi đè route tĩnh của BaseScreenFragment để lưu DRAFT rồi mới điều hướng kèm testId
        binding.btnTestDraftQuestions2.setOnClickListener(
                v -> handleSaveDraftAndProceed(TestSettingsViewModel.TARGET_EDIT_SETTINGS)
        );
        binding.btnTestPublishTest2.setOnClickListener(
                v -> handleSaveDraftAndProceed(TestSettingsViewModel.TARGET_DETAILS_DRAFT)
        );
    }


    // ==================== LƯU & XUẤT BẢN (SAVE & PUBLISH) ====================

    /**
     * Kiểm tra dữ liệu hợp lệ, lưu bài kiểm tra ở trạng thái DRAFT và chuyển bước tiếp theo.
     * Không gọi publishTest tại màn hình này.
     */
    private void handleSaveDraftAndProceed(int targetDestination) {
        if (binding == null) {
            return;
        }
        String name = binding.etTestTestTestNameInput.getText().toString().trim();
        String durationStr = binding.etTestTestNhapDuration.getText().toString().trim();
        String description = binding.etTestTestGroupReview2.getText().toString().trim();

        currentTestName = name;
        currentDuration = durationStr;
        currentDescription = description;

        if (TextUtils.isEmpty(name) || TextUtils.isEmpty(durationStr) || TextUtils.isEmpty(description)) {
            Toast.makeText(requireContext(), "Vui lòng nhập đầy đủ thông tin", Toast.LENGTH_SHORT).show();
            return;
        }

        if (name.length() > MAX_TITLE_LENGTH) {
            Toast.makeText(requireContext(), "Tên bộ kiểm tra tối đa 200 ký tự", Toast.LENGTH_SHORT).show();
            return;
        }

        if (description.length() > MAX_DESCRIPTION_LENGTH) {
            Toast.makeText(requireContext(), "Mô tả tối đa 2000 ký tự", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!durationStr.matches("\\d+")) {
            Toast.makeText(requireContext(), "Thời gian chỉ được chứa số", Toast.LENGTH_SHORT).show();
            return;
        }

        int minutes;
        try {
            minutes = Integer.parseInt(durationStr);
        } catch (NumberFormatException e) {
            minutes = 0;
        }
        if (minutes <= 0) {
            Toast.makeText(requireContext(), "Thời gian làm bài phải lớn hơn 0 phút", Toast.LENGTH_SHORT).show();
            return;
        }

        TestSetting setting = new TestSetting(
                viewModel.getCreatedTestId(),
                name,
                durationStr,
                description,
                isShuffleQuestions,
                isShuffleAnswers,
                isShowResults
        );

        viewModel.saveDraftAndProceed(setting, targetDestination);
    }

    /**
     * Đồng bộ testId đã tạo sang SavedStateHandle của màn trước (TestEnterQuestionsFragment)
     * và arguments hiện tại để khi người dùng bấm Back không tạo lại bản nháp trùng lặp.
     */
    private void propagateCreatedTestId(long newTestId) {
        if (newTestId <= 0L) {
            return;
        }
        Bundle args = getArguments();
        if (args != null) {
            args.putLong(TestNavArgs.ARG_TEST_ID, newTestId);
        }
        try {
            NavController navController = NavHostFragment.findNavController(this);
            NavBackStackEntry previous = navController.getPreviousBackStackEntry();
            if (previous != null) {
                previous.getSavedStateHandle().set(TestNavArgs.ARG_TEST_ID, newTestId);
            }
        } catch (IllegalStateException ignored) {
        }
    }
}
