package com.doan.studyy.features.test.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.databinding.S04TestMyTestsFragmentBinding;
import com.doan.studyy.features.test.viewmodel.MyTestsViewModel;

public class MyTestsFragment extends TestFragment {

    private S04TestMyTestsFragmentBinding binding;
    private MyTestsViewModel viewModel;

    public MyTestsFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S04TestMyTestsFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(MyTestsViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
