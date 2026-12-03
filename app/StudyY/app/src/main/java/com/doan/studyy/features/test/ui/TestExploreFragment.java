package com.doan.studyy.features.test.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.features.test.viewmodel.TestFlowViewModel;

/** Màn "Khám phá đề": đề công khai từ server, lọc theo tên ngay trên máy. */
public final class TestExploreFragment extends BaseScreenFragment {

    public TestExploreFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        TestFlowViewModel viewModel = new ViewModelProvider(this).get(TestFlowViewModel.class);
        TestListBinder.Binder binder = TestListBinder.bind(this, view, TestListBinder.EXPLORE);

        viewModel.getTests().observe(getViewLifecycleOwner(), r -> {
            if (r != null && r.isSuccess() && r.getData() != null) {
                binder.setRows(TestListBinder.fromTests(r.getData().getContent()));
            }
        });
        TestListBinder.bindErrors(this, viewModel);
        viewModel.loadExplore(null);
    }
}
