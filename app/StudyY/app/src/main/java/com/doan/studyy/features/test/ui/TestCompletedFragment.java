package com.doan.studyy.features.test.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.features.test.viewmodel.TestFlowViewModel;

/** Màn "Đã làm": các lượt đã nộp của người dùng, lấy từ server. */
public final class TestCompletedFragment extends BaseScreenFragment {

    public TestCompletedFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        TestFlowViewModel viewModel = new ViewModelProvider(this).get(TestFlowViewModel.class);
        TestListBinder.Binder binder = TestListBinder.bind(this, view, TestListBinder.COMPLETED);

        viewModel.getAttempts().observe(getViewLifecycleOwner(), r -> {
            if (r != null && r.isSuccess() && r.getData() != null) {
                binder.setRows(TestListBinder.fromAttempts(r.getData().getContent()));
            }
        });
        TestListBinder.bindErrors(this, viewModel);
        viewModel.loadCompleted();
    }
}
