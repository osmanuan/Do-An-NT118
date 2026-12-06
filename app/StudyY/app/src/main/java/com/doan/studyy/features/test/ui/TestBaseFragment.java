package com.doan.studyy.features.test.ui;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.databinding.S04TestBaseFragmentBinding;
import com.doan.studyy.features.test.data.model.TestBox;
import com.doan.studyy.features.test.data.model.TestNavArgs;
import com.doan.studyy.features.test.ui.adapter.TestBoxAdapter;
import com.doan.studyy.features.test.viewmodel.TestBaseViewModel;
import com.doan.studyy.features.test.viewmodel.TestViewModel;

/** Màn danh sách đề kiểm tra: Khám phá, Bài của tôi và Đã làm. */
public final class TestBaseFragment extends BaseScreenFragment {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    private static final long SEARCH_DELAY_MILLIS = 400L;

    private S04TestBaseFragmentBinding binding;
    private TestBaseViewModel viewModel;

    // adapter của từng tab danh sách bài kiểm tra
    private TestBoxAdapter exploreAdapter;
    private TestBoxAdapter myTestsAdapter;
    private TestBoxAdapter completedAdapter;

    private final Runnable searchTask = new Runnable() {
        @Override
        public void run() {
            if (viewModel != null && binding != null) {
                viewModel.setQuery(binding.etTestTestSearch2.getText().toString());
                viewModel.loadActiveTab();
            }
        }
    };

    public TestBaseFragment() {
    }


    // ==================== VÒNG ĐỜI (LIFECYCLE) ====================
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S04TestBaseFragmentBinding.bind(view);

        viewModel = new ViewModelProvider(
                this,
                new TestViewModel.Factory(requireActivity().getApplication())
        ).get(TestBaseViewModel.class);

        // ================= Gọi các hàm setup ban đầu =================
        setupRecyclerViews();
        displayTestLists();
        setupSearch();
        setupTabs();
        setupNavigation();

        viewModel.loadExploreTests();
        viewModel.loadMyTests();
        viewModel.loadCompletedTests();
    }

    @Override
    public void onDestroyView() {
        if (binding != null) {
            binding.etTestTestSearch2.removeCallbacks(searchTask);
        }
        super.onDestroyView();
        // giải phóng adapter và view khi fragment bị hủy giao diện để tránh rò rỉ bộ nhớ
        exploreAdapter = null;
        myTestsAdapter = null;
        completedAdapter = null;
        binding = null;
    }


    // ==================== HIỂN THỊ DỮ LIỆU (DISPLAY DATA) ====================

    // Khởi tạo adapter và gắn cho từng RecyclerView theo tab
    private void setupRecyclerViews() {
        if (binding == null) return;
        exploreAdapter = createAdapter(0);
        myTestsAdapter = createAdapter(1);
        completedAdapter = createAdapter(2);

        binding.layoutExplore.rvTestList.setAdapter(exploreAdapter);
        binding.layoutMyTests.rvTestList.setAdapter(myTestsAdapter);
        binding.layoutCompleted.rvTestList.setAdapter(completedAdapter);
    }

    // Tạo adapter cho từng tab danh sách bài kiểm tra
    private TestBoxAdapter createAdapter(int tabIndex) {
        return new TestBoxAdapter(new TestBoxAdapter.OnItemClickListener() {
            @Override
            public void onItemClick(TestBox item) {
                if (item == null) {
                    return;
                }
                NavController navController = NavHostFragment.findNavController(TestBaseFragment.this);
                Bundle args = new Bundle();
                args.putLong(TestNavArgs.ARG_TEST_ID, item.getTestId());
                // Tab "Đã làm" cũng vào chi tiết đề: ở đó có câu hỏi và các lần làm.
                args.putBoolean(TestNavArgs.ARG_IS_OWNER, tabIndex == 1 || item.isOwner());
                if (item.getStatus() != null) {
                    args.putString(TestNavArgs.ARG_TEST_STATUS, item.getStatus());
                }
                NavRoutes.navigate(navController, R.id.cl_test_details_root, null, args);
            }

            @Override
            public void onShareClick(TestBox item) {
                shareTestCode(item);
            }
        });
    }

    // Lắng nghe dữ liệu từ ViewModel và cập nhật danh sách hiển thị
    private void displayTestLists() {
        if (binding == null) return;
        viewModel.getExploreTests().observe(getViewLifecycleOwner(), list -> {
            if (binding == null || exploreAdapter == null) return;
            exploreAdapter.submitList(list);
            binding.layoutExplore.tvTestEmptyTestsMessage.setVisibility(
                    list == null || list.isEmpty() ? View.VISIBLE : View.GONE
            );
        });

        viewModel.getMyTests().observe(getViewLifecycleOwner(), list -> {
            if (binding == null || myTestsAdapter == null) return;
            myTestsAdapter.submitList(list);
            binding.layoutMyTests.tvTestEmpty.setVisibility(
                    list == null || list.isEmpty() ? View.VISIBLE : View.GONE
            );
        });

        viewModel.getCompletedTests().observe(getViewLifecycleOwner(), list -> {
            if (binding == null || completedAdapter == null) return;
            completedAdapter.submitList(list);
            binding.layoutCompleted.tvTestEmptyCompletedTests.setVisibility(
                    list == null || list.isEmpty() ? View.VISIBLE : View.GONE
            );
        });

        viewModel.getError().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                Toast.makeText(requireContext(), error.getUserMessage(), Toast.LENGTH_LONG).show();
                viewModel.clearError();
            }
        });
    }


    // ==================== TƯƠNG TÁC NGƯỜI DÙNG (USER INTERACTION) ====================

    // Thiết lập tìm kiếm có độ trễ 400ms theo tên hoặc mã đề
    private void setupSearch() {
        if (binding == null) return;
        binding.etTestTestSearch2.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (binding == null) return;
                binding.etTestTestSearch2.removeCallbacks(searchTask);
                binding.etTestTestSearch2.postDelayed(searchTask, SEARCH_DELAY_MILLIS);
            }
        });
    }

    // Thiết lập sự kiện chuyển đổi giữa các tab
    private void setupTabs() {
        if (binding == null) return;
        binding.tvTestExplore2.setOnClickListener(v -> {
            selectTab(0);
            viewModel.loadExploreTests();
        });
        binding.btnTestMyTests2.setOnClickListener(v -> {
            selectTab(1);
            viewModel.loadMyTests();
        });
        binding.btnTestCompleted4.setOnClickListener(v -> {
            selectTab(2);
            viewModel.loadCompletedTests();
        });

        int initialTab = resolveInitialTab();
        selectTab(initialTab);
    }

    private int resolveInitialTab() {
        NavController controller = NavHostFragment.findNavController(this);
        NavDestination current = controller.getCurrentDestination();
        if (current != null) {
            if (current.getId() == R.id.cl_test_my_tests_root) {
                return 1;
            }
            if (current.getId() == R.id.cl_test_completed_root) {
                return 2;
            }
        }
        return viewModel != null ? viewModel.getActiveTab() : 0;
    }

    // Hiển thị nội dung tab tương ứng và cập nhật trạng thái tab đang chọn
    private void selectTab(int index) {
        if (binding == null) return;
        if (viewModel != null) {
            viewModel.setActiveTab(index);
        }
        binding.layoutExplore.getRoot().setVisibility(index == 0 ? View.VISIBLE : View.GONE);
        binding.layoutMyTests.getRoot().setVisibility(index == 1 ? View.VISIBLE : View.GONE);
        binding.layoutCompleted.getRoot().setVisibility(index == 2 ? View.VISIBLE : View.GONE);

        updateTabStyle(binding.tvTestExplore2, index == 0);
        updateTabStyle(binding.btnTestMyTests2, index == 1);
        updateTabStyle(binding.btnTestCompleted4, index == 2);
    }

    // Cập nhật giao diện cho tab đang chọn hoặc mặc định
    private void updateTabStyle(TextView tab, boolean isSelected) {
        if (isSelected) {
            tab.setBackgroundResource(R.drawable.bg_rectangle_13radius_blue_light);
            tab.setTextColor(ContextCompat.getColor(requireContext(), R.color.study_blue));
            tab.setTypeface(null, Typeface.BOLD);
        } else {
            tab.setBackgroundResource(R.drawable.bg_rectangle_13radius_white);
            tab.setTextColor(Color.parseColor("#ff5f6b84"));
            tab.setTypeface(null, Typeface.NORMAL);
        }
    }


    // ==================== ĐIỀU HƯỚNG & HÀNH ĐỘNG (NAVIGATION & ACTIONS) ====================

    // Ghi đè nút tạo bộ kiểm tra để truyền testId = 0L qua Bundle
    private void setupNavigation() {
        if (binding == null) return;
        binding.layoutMyTests.btnTestCreateTest.setOnClickListener(v -> {
            Bundle args = new Bundle();
            args.putLong(TestNavArgs.ARG_TEST_ID, 0L);
            NavRoutes.navigate(
                    NavHostFragment.findNavController(this),
                    R.id.cl_test_enter_questions_root,
                    null,
                    args
            );
        });
    }

    private void shareTestCode(@Nullable TestBox item) {
        if (item == null || TextUtils.isEmpty(item.getCode())) {
            Toast.makeText(requireContext(), "Bài kiểm tra chưa có mã chia sẻ", Toast.LENGTH_SHORT).show();
            return;
        }
        String title = item.getTitle() != null ? item.getTitle() : "";
        String shareText = title.isEmpty()
                ? ("Mã bài kiểm tra StudyY: " + item.getCode())
                : (title + "\nMã bài kiểm tra StudyY: " + item.getCode());
        Intent sendIntent = new Intent(Intent.ACTION_SEND);
        sendIntent.setType("text/plain");
        sendIntent.putExtra(Intent.EXTRA_TEXT, shareText);
        startActivity(Intent.createChooser(sendIntent, "Chia sẻ bài kiểm tra"));
    }
}
