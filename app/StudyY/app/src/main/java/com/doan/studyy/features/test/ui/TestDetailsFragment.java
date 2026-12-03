package com.doan.studyy.features.test.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.data.model.TestDetailRemote;
import com.doan.studyy.features.test.data.TestSession;
import com.doan.studyy.features.test.viewmodel.TestFlowViewModel;

/** Màn chi tiết đề: tải đề từ server và mở một lượt làm bài mới. */
public final class TestDetailsFragment extends BaseScreenFragment {

    private TestFlowViewModel viewModel;
    @Nullable
    private TestDetailRemote detail;

    public TestDetailsFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(TestFlowViewModel.class);
        View start = view.findViewById(R.id.btn_test_start);
        start.setEnabled(false);

        viewModel.getDetail().observe(getViewLifecycleOwner(), state -> {
            if (state == null || !state.isSuccess() || state.getData() == null) {
                return;
            }
            detail = state.getData();
            ((TextView) view.findViewById(R.id.tv_test_title)).setText(detail.getTitle());
            ((TextView) view.findViewById(R.id.tv_test_description)).setText(
                    detail.getQuestionCount() + " câu · "
                            + Math.max(1, detail.getDurationSeconds() / 60) + " phút"
                            + (detail.getDescription().isEmpty()
                            ? "" : "\n" + detail.getDescription()));
            start.setEnabled(detail.getQuestionCount() > 0);
        });

        viewModel.getStarted().observe(getViewLifecycleOwner(), state -> {
            if (state == null || !state.isSuccess() || state.getData() == null || detail == null) {
                return;
            }
            TestSession.start(detail, state.getData(), System.currentTimeMillis());
            viewModel.clearStarted();
            NavRoutes.navigate(NavHostFragment.findNavController(this),
                    R.id.cl_test_taking_root);
        });

        viewModel.getError().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                Toast.makeText(requireContext(), error.getUserMessage(),
                        Toast.LENGTH_LONG).show();
                viewModel.clearError();
            }
        });

        start.setOnClickListener(v -> {
            if (detail != null) {
                viewModel.start(detail.getId());
            }
        });

        viewModel.loadDetail(TestSession.selectedTestId());
    }
}
