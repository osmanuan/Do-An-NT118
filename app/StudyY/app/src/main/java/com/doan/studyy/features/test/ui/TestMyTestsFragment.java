package com.doan.studyy.features.test.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.features.test.viewmodel.TestFlowViewModel;

/** Màn "Bài của tôi": đề do chính người dùng tạo (cả bản nháp). */
public final class TestMyTestsFragment extends BaseScreenFragment {

    public TestMyTestsFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        TestFlowViewModel viewModel = new ViewModelProvider(this).get(TestFlowViewModel.class);
        TestListBinder.Binder binder = TestListBinder.bind(this, view, TestListBinder.MINE);

        viewModel.getTests().observe(getViewLifecycleOwner(), r -> {
            if (r != null && r.isSuccess() && r.getData() != null) {
                binder.setRows(TestListBinder.fromTests(r.getData().getContent()));
            }
        });
        TestListBinder.bindErrors(this, viewModel);
        viewModel.loadMine();
    }
}
