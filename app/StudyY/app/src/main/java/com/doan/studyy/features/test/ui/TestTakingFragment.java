package com.doan.studyy.features.test.ui;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.core.network.ApiException;
import com.doan.studyy.databinding.S04TestExitDialogBinding;
import com.doan.studyy.databinding.S04TestTakingFragmentBinding;
import com.doan.studyy.features.test.data.model.TestNavArgs;
import com.doan.studyy.features.test.tracking.TestTimeService;
import com.doan.studyy.features.study.ui.StudySessionTracker;
import com.doan.studyy.features.test.viewmodel.TestTakingViewModel;
import com.doan.studyy.features.test.viewmodel.TestViewModel;

/** Màn làm bài kiểm tra: hiển thị câu hỏi, lưu đáp án theo thời gian thực và nộp bài. */
public final class TestTakingFragment extends BaseScreenFragment {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    private S04TestTakingFragmentBinding binding;
    private TestTakingViewModel viewModel;
    private TextView selectedOptionView;
    // dialog xác nhận thoát hoặc nộp bài đang hiển thị
    private AlertDialog activeDialog;
    // binding của dialog hiện tại để cập nhật thời gian theo timer
    private S04TestExitDialogBinding activeDialogBinding;
    // id chuỗi thông báo hiện tại của dialog để format lại khi thời gian thay đổi
    private int activeDialogMessageRes;

    // cờ trạng thái kiểm soát đang có dialog xác nhận mở, chống đè sự kiện
    private boolean isDialogOpen = false;
    // cờ đánh dấu người dùng đã nộp bài hoặc chủ động thoát bài
    private boolean isTestFinishedOrExited = false;
    // tính thời gian làm bài vào thống kê Luyện đề (study-session loại TEST)
    private final StudySessionTracker sessionTracker =
            new StudySessionTracker(com.doan.studyy.data.model.StudyActivityType.TEST);

    // xin quyền thông báo trên Android 13+ để hiển thị đồng hồ trên notification bar
    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted && isAdded() && viewModel != null
                        && !viewModel.isReadOnly()
                        && !viewModel.isSubmitting()
                        && !viewModel.isFinished()
                        && viewModel.getEndTimeMs() > System.currentTimeMillis()
                        && !isTestFinishedOrExited) {
                    TestTimeService.refreshNotificationIfRunning();
                    TestTimeService.start(requireContext(), viewModel.getEndTimeMs());
                }
            });

    public TestTakingFragment() {
    }

    // ==================== VÒNG ĐỜI (LIFECYCLE) ====================
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S04TestTakingFragmentBinding.bind(view);
        isTestFinishedOrExited = false;

        viewModel = new ViewModelProvider(
                this,
                new TestViewModel.Factory(requireActivity().getApplication())
        ).get(TestTakingViewModel.class);

        // ================= Gọi các hàm setup ban đầu =================
        displayQuestions();
        displayTimer();
        displayTimerNotificationBar();
        displayCurrentIndex();
        setUpProgressBar();
        observeSubmissionAndErrors();
        nextQuestion();
        previousQuestion();
        openQuestionList();
        exitTest();

        // Xử lý khi người dùng chọn một đáp án
        binding.btnTestOptionA.setOnClickListener(v -> chooseAnswer((TextView) v, 'A'));
        binding.btnTestOptionB.setOnClickListener(v -> chooseAnswer((TextView) v, 'B'));
        binding.btnTestOptionC.setOnClickListener(v -> chooseAnswer((TextView) v, 'C'));
        binding.btnTestOptionD.setOnClickListener(v -> chooseAnswer((TextView) v, 'D'));

        // Xử lý khi người dùng ấn nút đánh dấu (bookmark) câu hỏi
        binding.btnTestBookmark.setOnClickListener(v -> {
            if (viewModel.isReadOnly()) {
                return;
            }
            if (viewModel.isMarked()) {
                viewModel.mark(false);
                binding.ivTestBookmarkStar.setImageResource(R.drawable.ic_star_bookmark_unmark);
            } else {
                binding.ivTestBookmarkStar.setImageResource(R.drawable.ic_star_bookmark);
                viewModel.mark(true);
            }
        });

        observePickedQuestion();
        loadSessionFromArguments();
    }

    // Sơ đồ câu hỏi trả về vị trí câu được chọn: nhảy tới đúng câu đó
    private void observePickedQuestion() {
        androidx.navigation.NavBackStackEntry entry =
                NavHostFragment.findNavController(this).getCurrentBackStackEntry();
        if (entry == null) {
            return;
        }
        final androidx.lifecycle.SavedStateHandle handle = entry.getSavedStateHandle();
        handle.<Integer>getLiveData(TestNavArgs.RESULT_PICKED_INDEX, -1)
                .observe(getViewLifecycleOwner(), index -> {
                    if (index != null && index >= 0) {
                        handle.set(TestNavArgs.RESULT_PICKED_INDEX, -1);
                        viewModel.goToQuestion(index);
                    }
                });
    }

    private void loadSessionFromArguments() {
        Bundle args = getArguments();
        long testId = args != null ? args.getLong(TestNavArgs.ARG_TEST_ID, 0L) : 0L;
        long attemptId = args != null ? args.getLong(TestNavArgs.ARG_ATTEMPT_ID, 0L) : 0L;
        boolean retryWrong = args != null && args.getBoolean(TestNavArgs.ARG_RETRY_WRONG, false);
        boolean readOnly = args != null && args.getBoolean(TestNavArgs.ARG_READ_ONLY, false);
        int startIndex = args != null ? args.getInt(TestNavArgs.ARG_START_INDEX, -1) : -1;
        viewModel.loadSession(testId, attemptId, retryWrong, readOnly, startIndex);
    }

    @Override
    public void onResume() {
        super.onResume();
        startTrackerIfTaking();
    }

    /** Chỉ tính giờ khi bài đã tải xong, đang làm (không xem lại / đã nộp). */
    private void startTrackerIfTaking() {
        if (viewModel != null && isResumed() && viewModel.getTotalQuestions() > 0
                && !viewModel.isReadOnly() && !viewModel.isFinished()
                && !viewModel.isSubmitting() && !isTestFinishedOrExited) {
            sessionTracker.start();
        }
    }

    @Override
    public void onPause() {
        sessionTracker.stop();
        super.onPause();
    }

    @Override
    public void onStop() {
        super.onStop();
        // lưu tiến độ làm bài vào roomdb khi màn hình tắt hoặc người dùng rời app
        if (getActivity() != null && !requireActivity().isChangingConfigurations()
                && !isTestFinishedOrExited && viewModel != null) {
            viewModel.sendData(false);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // đóng dialog nếu đang mở để tránh rò rỉ cửa sổ khi view bị hủy
        if (activeDialog != null && activeDialog.isShowing()) {
            activeDialog.dismiss();
        }
        activeDialog = null;
        activeDialogBinding = null;
        activeDialogMessageRes = 0;
        isDialogOpen = false;
        // giải phóng view khi fragment bị hủy giao diện để tránh rò rỉ bộ nhớ
        selectedOptionView = null;
        binding = null;
    }


    // ==================== HIỂN THỊ DỮ LIỆU (DISPLAY DATA) ====================

    // Khởi tạo thanh tiến trình (progress bar)
    private void setUpProgressBar() {
        viewModel.getRawCurrentIndex().observe(getViewLifecycleOwner(), index -> {
            if (binding == null || index == null) {
                return;
            }
            startTrackerIfTaking(); // bài vừa tải xong khi màn hình đang mở
            int total = viewModel.getTotalQuestions();
            if (total > 0) {
                binding.pbTestProgressBar.setMax(total);
                binding.pbTestProgressBar.setProgress(index + 1);
            }
            binding.tvTestQuestionNumber.setText("Câu hỏi số " + (index + 1));
            // cập nhật chữ nút Tiếp theo / Nộp bài khi mở hoặc chuyển câu
            binding.btnTestTiepTheo.setText(viewModel.lastQuestion());
        });
    }

    // Hiển thị nội dung câu hỏi và ẩn/hiện động 2..4 đáp án
    private void displayQuestions() {
        viewModel.getQuestion().observe(getViewLifecycleOwner(), question -> {
            if (question == null || binding == null) {
                return;
            }
            binding.tvTestQuestionContent.setText(question.getContent());
            bindOptionView(binding.btnTestOptionA, question.getOption1());
            bindOptionView(binding.btnTestOptionB, question.getOption2());
            bindOptionView(binding.btnTestOptionC, question.getOption3());
            bindOptionView(binding.btnTestOptionD, question.getOption4());

            // xóa highlight câu cũ và khôi phục trạng thái câu hiện tại
            if (selectedOptionView != null) {
                setToBaseCase(selectedOptionView);
                selectedOptionView = null;
            }
            stateAssigned();
            binding.btnTestTiepTheo.setText(viewModel.lastQuestion());
        });

        viewModel.getReadOnlyMode().observe(getViewLifecycleOwner(), readOnly -> {
            if (binding == null) {
                return;
            }
            boolean isReadOnly = Boolean.TRUE.equals(readOnly);
            binding.btnTestBookmark.setEnabled(!isReadOnly);
            binding.btnTestBookmark.setClickable(!isReadOnly);
            binding.btnTestTiepTheo.setText(viewModel.lastQuestion());
        });
    }

    private void bindOptionView(@NonNull TextView optionView, @Nullable String text) {
        if (!TextUtils.isEmpty(text)) {
            optionView.setVisibility(View.VISIBLE);
            optionView.setText(text);
        } else {
            optionView.setVisibility(View.GONE);
            optionView.setText("");
        }
    }

    // Hiển thị bộ đếm thời gian
    @SuppressLint("DefaultLocale")
    private void displayTimer() {
        viewModel.getTime().observe(getViewLifecycleOwner(), time -> {
            if (binding == null) {
                return;
            }
            binding.tvTestTimer.setText(time);
            // cập nhật thời gian trực tiếp trên dialog nếu dialog đang mở
            if (activeDialog != null && activeDialog.isShowing()
                    && activeDialogBinding != null && activeDialogMessageRes != 0) {
                activeDialogBinding.tvTestExitWarning.setText(
                        getString(activeDialogMessageRes, time)
                );
            }
        });
    }

    // Hiển thị bộ đếm thời gian trên thanh trạng thái khi người dùng tắt màn hình
    private void displayTimerNotificationBar() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(
                        requireContext(),
                        Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        }

        viewModel.getEndTime().observe(getViewLifecycleOwner(), endTimeMs -> {
            if (endTimeMs != null
                    && endTimeMs > System.currentTimeMillis()
                    && !viewModel.isSubmitting()
                    && !viewModel.isFinished()
                    && !viewModel.isReadOnly()
                    && !isTestFinishedOrExited) {
                TestTimeService.start(requireContext(), endTimeMs);
            }
        });
    }

    // Hiển thị chỉ số câu hỏi hiện tại (ví dụ: 1/10)
    private void displayCurrentIndex() {
        viewModel.getCurrentIndex().observe(getViewLifecycleOwner(), index -> {
            if (binding != null) {
                binding.tvTestQuestionCounter.setText(index);
            }
        });
    }

    private void observeSubmissionAndErrors() {
        viewModel.getSubmittedNavigation().observe(getViewLifecycleOwner(), nav -> {
            if (nav == null) {
                return;
            }
            isTestFinishedOrExited = true;
            sessionTracker.stop();
            if (activeDialog != null && activeDialog.isShowing()) {
                activeDialog.dismiss();
            }
            TestTimeService.stop(requireContext());
            viewModel.clearSubmittedNavigation();

            Bundle args = new Bundle();
            args.putLong(TestNavArgs.ARG_TEST_ID, nav.testId);
            args.putLong(TestNavArgs.ARG_ATTEMPT_ID, nav.attemptId);
            args.putBoolean(TestNavArgs.ARG_FROM_SUBMIT, true);
            NavOptions options = new NavOptions.Builder()
                    .setPopUpTo(R.id.cl_test_taking_root, true)
                    .build();
            NavRoutes.navigate(
                    NavHostFragment.findNavController(this),
                    R.id.cl_test_results_root,
                    options,
                    args
            );
        });

        viewModel.getAnswerSaveState().observe(getViewLifecycleOwner(), state -> {
            if (state != null && state.isError() && state.getError() != null) {
                ApiException err = state.getError();
                if (err.getHttpStatus() == 409) {
                    viewModel.clearError();
                    viewModel.submitTest();
                }
            }
        });

        viewModel.getError().observe(getViewLifecycleOwner(), error -> {
            if (error == null) {
                return;
            }
            if (error.getHttpStatus() == 409) {
                viewModel.clearError();
                viewModel.submitTest();
                return;
            }
            viewModel.clearError();
        });

        viewModel.getActionError().observe(getViewLifecycleOwner(), message -> {
            if (message != null) {
                viewModel.clearActionError();
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
            }
        });
    }


    // ==================== TƯƠNG TÁC LÀM BÀI (USER INTERACTION) ====================

    // Hàm xử lý việc chọn đáp án
    private void chooseAnswer(TextView tv, char answer) {
        if (viewModel.isReadOnly()) {
            return;
        }
        // lưu đáp án hiện tại của câu đang làm
        String currentChoice = viewModel.getChoice();
        if (currentChoice.equals("" + answer)) {
            setToBaseCase(tv);
            viewModel.cancelAnswer(answer);
            selectedOptionView = null;
        } else {
            // lưu view đáp án đã chọn trước đó để bỏ highlight
            TextView prevView = convertStringToView(currentChoice);
            if (prevView != null) {
                setToBaseCase(prevView);
            }
            setToPickedCase(tv);
            viewModel.chooseAnswer(answer);
            setSelectedOptionView(tv);
        }
    }

    private void setSelectedOptionView(TextView tv) {
        selectedOptionView = tv;
    }

    // Khôi phục giao diện mặc định cho một lựa chọn
    private void setToBaseCase(TextView tv) {
        tv.setBackgroundResource(R.drawable.bg_rectangle_12radius_white_stroke_gray_border_light);
        tv.setTypeface(getResources().getFont(R.font.roboto), Typeface.NORMAL);
    }

    // Thay đổi giao diện cho lựa chọn đã được người dùng nhấn
    private void setToPickedCase(TextView tv) {
        tv.setBackgroundResource(R.drawable.bg_rectangle_12radius_blue_light_stroke_blue);
        tv.setTypeface(getResources().getFont(R.font.roboto), Typeface.BOLD);
    }

    // Trả về view Textview dựa trên đáp án đang chọn (A, B, C, D)
    private TextView convertStringToView(String answer) {
        switch (answer) {
            case "A":
                return binding.btnTestOptionA;
            case "B":
                return binding.btnTestOptionB;
            case "C":
                return binding.btnTestOptionC;
            case "D":
                return binding.btnTestOptionD;
            default:
                return null;
        }
    }

    // Thiết lập lại trạng thái giao diện hiện tại cho bookmark và đáp án đã chọn (nếu có)
    private void stateAssigned() {
        if (!viewModel.getChoice().equals("0")) {
            TextView chosen = convertStringToView(viewModel.getChoice());
            if (chosen != null) {
                setToPickedCase(chosen);
                selectedOptionView = chosen;
            }
        }
        binding.ivTestBookmarkStar.setImageResource(R.drawable.ic_star_bookmark_unmark);
        if (viewModel.isMarked()) {
            binding.ivTestBookmarkStar.setImageResource(R.drawable.ic_star_bookmark);
        }
    }


    // ==================== ĐIỀU HƯỚNG CÂU HỎI (QUESTION NAVIGATION) ====================

    // Xử lý trạng thái khi người dùng nhấn nút chuyển câu tiếp theo
    // Văn bản sẽ đổi từ "Tiếp theo" sang "Nộp bài" nếu vị trí câu hỏi đang là câu cuối cùng
    private void nextQuestion() {
        binding.btnTestTiepTheo.setOnClickListener(v -> {
            if (viewModel.isLastQuestion()) {
                if (viewModel.isReadOnly()) {
                    isTestFinishedOrExited = true;
                    NavHostFragment.findNavController(this).popBackStack();
                    return;
                }
                if (!isDialogOpen) {
                    isDialogOpen = true;
                    binding.btnTestTiepTheo.setEnabled(false);
                    String remainingTime = viewModel.getRemainingTimeText();
                    showConfirmDialog(
                            R.string.tv_test_nop_bai_kiem_tra,
                            R.string.tv_test_submit_dialog_message,
                            remainingTime,
                            R.string.tv_test_nop_bai,
                            this::submitAndNavigateToResults,
                            binding.btnTestTiepTheo
                    );
                }
                return;
            }
            // chuyển tới câu hỏi kế tiếp
            viewModel.nextQuestion();
        });
    }

    // Cho phép người dùng quay lại câu hỏi trước đó khi nhấn nút "Quay lại"
    private void previousQuestion() {
        binding.btnTestPreviousQuestion.setOnClickListener(v -> viewModel.previousQuestion());
    }

    // Mở màn hình danh sách câu hỏi và truyền bundle trạng thái câu đã làm, đánh dấu, chưa làm
    private void openQuestionList() {
        binding.btnTestQuestionList2.setOnClickListener(v -> {
            Bundle bundle = new Bundle();
            bundle.putIntegerArrayList(TestNavArgs.ARG_FINISHED, viewModel.getFinishedQuestionIndexes());
            bundle.putIntegerArrayList(TestNavArgs.ARG_BOOKMARK, viewModel.getBookmarkedQuestionIndexes());
            bundle.putIntegerArrayList(TestNavArgs.ARG_NOT_FINISHED, viewModel.getNotFinishedQuestionIndexes());
            NavRoutes.navigate(
                    NavHostFragment.findNavController(this),
                    R.id.cl_test_question_list_root,
                    null,
                    bundle
            );
        });
    }


    // ==================== NỘP BÀI & THOÁT (SUBMIT & EXIT) ====================

    // nộp bài và chuyển sang màn hình kết quả khi submit hoàn tất
    private void submitAndNavigateToResults() {
        viewModel.submitTest();
    }

    // xử lý khi người dùng bấm nút thoát ở góc trên hoặc nút Back hệ thống
    private void exitTest() {
        binding.btnBack.setOnClickListener(v -> {
            if (viewModel.isReadOnly()) {
                isTestFinishedOrExited = true;
                NavHostFragment.findNavController(this).popBackStack();
                return;
            }
            if (!isDialogOpen) {
                isDialogOpen = true;
                v.setEnabled(false);
                showExitDialog(true);
            }
        });

        requireActivity().getOnBackPressedDispatcher().addCallback(
                getViewLifecycleOwner(),
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        if (viewModel.isReadOnly()) {
                            isTestFinishedOrExited = true;
                            NavHostFragment.findNavController(TestTakingFragment.this).popBackStack();
                            return;
                        }
                        if (!isDialogOpen) {
                            isDialogOpen = true;
                            showExitDialog(false);
                        }
                    }
                }
        );
    }

    // hiển thị dialog xác nhận thoát bài và lưu tiến độ nếu đồng ý
    private void showExitDialog(boolean changingStateBtnAndBackPressed) {
        // thời gian dạng text đang hiển thị trên màn hình
        String remainingTime = viewModel.getRemainingTimeText();
        showConfirmDialog(
                R.string.tv_test_thoat_bai_kiem_tra,
                R.string.tv_test_exit_dialog_message,
                remainingTime,
                R.string.tv_test_thoat_bai,
                () -> {
                    isTestFinishedOrExited = true;
                    TestTimeService.stop(requireContext());
                    // lưu tiến độ làm bài hiện tại vào roomdb
                    viewModel.sendData(false);
                    NavHostFragment.findNavController(this).popBackStack();
                },
                changingStateBtnAndBackPressed ? binding.btnBack : null
        );
    }

    // hiển thị dialog xác nhận từ layout s04_test_exit_dialog
    private void showConfirmDialog(
            @StringRes int titleRes,
            @StringRes int messageRes,
            String remainingTime,
            @StringRes int confirmTextRes,
            Runnable onConfirm,
            View btnEnabled
    ) {
        // binding các view bên trong layout dialog thoát / nộp bài
        S04TestExitDialogBinding dialogBinding = S04TestExitDialogBinding.inflate(getLayoutInflater());
        dialogBinding.tvTestThoatBaiKiemTra.setText(titleRes);
        dialogBinding.tvTestExitWarning.setText(getString(messageRes, remainingTime));
        dialogBinding.btnTestThoatBai.setText(confirmTextRes);

        // dialog dùng để hiển thị popup xác nhận cho người dùng; chặn back/chạm ngoài để không hiện lặp lại
        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setView(dialogBinding.getRoot())
                .setCancelable(false)
                .create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        activeDialog = dialog;
        activeDialogBinding = dialogBinding;
        activeDialogMessageRes = messageRes;

        dialog.setOnDismissListener(d -> {
            activeDialog = null;
            activeDialogBinding = null;
            activeDialogMessageRes = 0;
            isDialogOpen = false;
            if (btnEnabled != null && binding != null) {
                btnEnabled.setEnabled(true);
            }
        });

        // không đồng ý: tắt dialog và tiếp tục làm bài
        dialogBinding.btnTestContinueLamBai.setOnClickListener(v -> dialog.dismiss());
        // đồng ý: tắt dialog và chạy hành động xác nhận
        dialogBinding.btnTestThoatBai.setOnClickListener(v -> {
            v.setEnabled(false);
            dialog.dismiss();
            onConfirm.run();
        });

        dialog.show();
    }
}
