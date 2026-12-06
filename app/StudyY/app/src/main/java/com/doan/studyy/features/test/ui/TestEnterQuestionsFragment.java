package com.doan.studyy.features.test.ui;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavBackStackEntry;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.databinding.S04TestEnterQuestionsFragmentBinding;
import com.doan.studyy.features.test.data.TestQuestionImportParser;
import com.doan.studyy.features.test.data.model.TestEnterManual;
import com.doan.studyy.features.test.data.model.TestNavArgs;
import com.doan.studyy.features.test.viewmodel.TestEnterQuestionsViewModel;
import com.doan.studyy.features.test.viewmodel.TestViewModel;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Màn hình "Danh sách câu hỏi" (module 4).
 */
public final class TestEnterQuestionsFragment extends BaseScreenFragment {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    private static final ExecutorService IO_EXECUTOR = Executors.newSingleThreadExecutor();

    private S04TestEnterQuestionsFragmentBinding binding;
    private TestEnterQuestionsViewModel viewModel;

    private long testId = 0L;
    private String selectedFilePath = "";
    private List<TestEnterManual> parsedQuestions = Collections.emptyList();
    private int stagedCount = 0;

    private final ActivityResultLauncher<String[]> filePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(),
            this::handlePickedUri
    );

    public TestEnterQuestionsFragment() {
    }


    // ==================== VÒNG ĐỜI (LIFECYCLE) ====================
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S04TestEnterQuestionsFragmentBinding.bind(view);

        Bundle args = getArguments();
        testId = args != null ? args.getLong(TestNavArgs.ARG_TEST_ID, 0L) : 0L;
        syncReturnedTestId();

        viewModel = new ViewModelProvider(
                this,
                new TestViewModel.Factory(requireActivity().getApplication())
        ).get(TestEnterQuestionsViewModel.class);

        // ================= Gọi các hàm setup ban đầu =================
        displayMappingCardState();
        setupFilePicker();
        setupNavigationActions();

        viewModel.loadStagedQuestionCount(testId);
    }

    @Override
    public void onResume() {
        super.onResume();
        syncReturnedTestId();
        if (viewModel != null) {
            viewModel.loadStagedQuestionCount(testId);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // giải phóng view khi fragment bị hủy giao diện để tránh rò rỉ bộ nhớ
        binding = null;
    }


    // ==================== HIỂN THỊ DỮ LIỆU (DISPLAY DATA) ====================

    // Lắng nghe thay đổi tệp được chọn, câu hỏi nháp và cập nhật thẻ hiển thị
    private void displayMappingCardState() {
        try {
            NavBackStackEntry current = NavHostFragment.findNavController(this).getCurrentBackStackEntry();
            if (current != null) {
                current.getSavedStateHandle()
                        .<Long>getLiveData(TestNavArgs.ARG_TEST_ID)
                        .observe(getViewLifecycleOwner(), returnedId -> {
                            if (returnedId != null && returnedId > 0L && returnedId != testId) {
                                testId = returnedId;
                                Bundle args = getArguments();
                                if (args != null) {
                                    args.putLong(TestNavArgs.ARG_TEST_ID, testId);
                                }
                                viewModel.loadStagedQuestionCount(testId);
                            }
                        });
            }
        } catch (IllegalStateException ignored) {
        }

        viewModel.getSelectedFilePath().observe(getViewLifecycleOwner(), filePath -> {
            selectedFilePath = filePath != null ? filePath : "";
            updateMappingCardState();
        });

        viewModel.getParsedQuestions().observe(getViewLifecycleOwner(), questions -> {
            parsedQuestions = questions != null ? questions : Collections.emptyList();
            if (binding != null && !parsedQuestions.isEmpty()) {
                binding.etTestQuestionMapping.setText(TestQuestionImportParser.formatPreview(parsedQuestions));
            }
            updateMappingCardState();
        });

        viewModel.getStagedQuestionCount().observe(getViewLifecycleOwner(), count -> {
            stagedCount = count != null ? count : 0;
            updateMappingCardState();
        });

        viewModel.getImportError().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show();
                viewModel.clearImportError();
            }
        });

        viewModel.getError().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                Toast.makeText(requireContext(), error.getUserMessage(), Toast.LENGTH_LONG).show();
                viewModel.clearError();
            }
        });

        viewModel.getLoading().observe(getViewLifecycleOwner(), isLoading -> {
            if (binding != null) {
                binding.btnTestContinue.setEnabled(!Boolean.TRUE.equals(isLoading));
            }
        });

        viewModel.getContinueNavEvent().observe(getViewLifecycleOwner(), targetTestId -> {
            if (targetTestId != null) {
                viewModel.clearContinueNavEvent();
                Bundle navArgs = new Bundle();
                navArgs.putLong(TestNavArgs.ARG_TEST_ID, targetTestId);
                NavRoutes.navigate(
                        NavHostFragment.findNavController(this),
                        R.id.cl_test_settings_root,
                        null,
                        navArgs
                );
            }
        });
    }

    /**
     * Cập nhật trạng thái hiển thị của thẻ tệp và số câu hỏi nháp đã lưu.
     */
    private void updateMappingCardState() {
        if (binding == null) {
            return;
        }

        boolean hasFile = selectedFilePath != null && !selectedFilePath.isEmpty();
        boolean hasStaged = stagedCount > 0;
        boolean showInfo = hasFile || hasStaged;

        binding.tvTestQuestionMappingEmpty.setVisibility(showInfo ? View.GONE : View.VISIBLE);
        binding.llTestQuestionMappingInfo.setVisibility(showInfo ? View.VISIBLE : View.GONE);
        binding.tvTestValue.setVisibility(showInfo ? View.VISIBLE : View.GONE);

        if (hasFile) {
            binding.tvTestQuestionMappingTitle.setText(selectedFilePath);
            int parsedCount = parsedQuestions.size();
            String subtitle = parsedCount > 0
                    ? parsedCount + " câu · Đã nhận diện đáp án"
                    : "Đã nhận diện tệp";
            if (hasStaged) {
                subtitle = subtitle + " (+" + stagedCount + " câu nháp)";
            }
            binding.tvTestQuestionMappingSubtitle.setText(subtitle);
        } else if (hasStaged) {
            binding.tvTestQuestionMappingTitle.setText("Câu hỏi soạn thủ công");
            binding.tvTestQuestionMappingSubtitle.setText(stagedCount + " câu hỏi · Đã lưu bản nháp");
        }
    }


    // ==================== TƯƠNG TÁC NGƯỜI DÙNG (USER INTERACTION) ====================

    // Thiết lập nút chọn tệp PDF/Word/Excel/CSV
    private void setupFilePicker() {
        binding.clTestInputBox.setOnClickListener(v -> {
            // Bộ lọc MIME hẹp làm .csv/.xlsx bị ẩn trên nhiều máy; kiểm tra đuôi tệp ở parser.
            filePickerLauncher.launch(new String[]{"*/*"});
        });
    }

    private void handlePickedUri(@Nullable Uri uri) {
        if (uri == null || !isAdded()) {
            return;
        }
        final Context appContext = requireContext().getApplicationContext();
        final String fileName = getFileName(appContext, uri);

        IO_EXECUTOR.execute(() -> {
            try (InputStream in = appContext.getContentResolver().openInputStream(uri)) {
                if (in == null) {
                    postToast("Không đọc được tệp đã chọn");
                    return;
                }
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buffer = new byte[8192];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                    if (out.size() > TestQuestionImportParser.MAX_FILE_BYTES) {
                        postToast("Tệp vượt quá dung lượng tối đa 10 MB");
                        return;
                    }
                }
                byte[] bytes = out.toByteArray();
                if (viewModel != null) {
                    viewModel.parseImportedBytes(bytes, fileName);
                }
            } catch (IOException | SecurityException e) {
                postToast("Không đọc được tệp đã chọn");
            }
        });
    }

    private void postToast(@NonNull String message) {
        View root = binding == null ? null : binding.getRoot();
        if (root != null) {
            root.post(() -> {
                if (isAdded()) {
                    Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                }
            });
        }
    }

    /**
     * Trích xuất tên tệp từ Uri được trả về.
     */
    @NonNull
    private String getFileName(@NonNull Context context, @NonNull Uri uri) {
        String result = null;
        String scheme = uri.getScheme();

        if ("content".equals(scheme)) {
            try (Cursor cursor = context.getContentResolver()
                    .query(uri, null, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (nameIndex >= 0) {
                        result = cursor.getString(nameIndex);
                    }
                }
            } catch (RuntimeException ignored) {
                // Bỏ qua nếu provider không hỗ trợ DISPLAY_NAME
            }
        }

        if (result == null) {
            result = uri.getPath();
            if (result != null) {
                int cut = result.lastIndexOf('/');
                if (cut != -1) {
                    result = result.substring(cut + 1);
                }
            }
        }

        if (result != null && !result.isEmpty()) {
            return result;
        }

        return "unknown_file";
    }


    // ==================== ĐIỀU HƯỚNG & HÀNH ĐỘNG (NAVIGATION & ACTIONS) ====================

    private void syncReturnedTestId() {
        try {
            NavBackStackEntry current = NavHostFragment.findNavController(this).getCurrentBackStackEntry();
            if (current != null) {
                Long savedId = current.getSavedStateHandle().get(TestNavArgs.ARG_TEST_ID);
                if (savedId != null && savedId > 0L && savedId != testId) {
                    testId = savedId;
                    Bundle args = getArguments();
                    if (args != null) {
                        args.putLong(TestNavArgs.ARG_TEST_ID, testId);
                    }
                }
            }
        } catch (IllegalStateException ignored) {
        }
    }

    private void setupNavigationActions() {
        binding.btnTestManualQuestions2.setOnClickListener(v -> {
            Bundle navArgs = new Bundle();
            navArgs.putLong(TestNavArgs.ARG_TEST_ID, testId);
            NavRoutes.navigate(
                    NavHostFragment.findNavController(this),
                    R.id.cl_test_enter_manual_root,
                    null,
                    navArgs
            );
        });

        binding.btnTestContinue.setOnClickListener(v -> {
            if (viewModel != null) {
                viewModel.continueToSettings(testId);
            }
        });
    }
}
