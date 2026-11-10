package com.doan.studyy.features.study.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.R;
import com.doan.studyy.databinding.S08StudyoutTimingFragmentBinding;
import com.doan.studyy.features.study.viewmodel.TimingViewModel;

/**
 * Man hinh 1/5: giai thich cach ghi nhan thoi gian.
 *
 * <p>Nut "Bắt đầu học ngoài app" tao phien {@code OUTSIDE_STUDY} o trang thai
 * {@code WAITING} (chua tinh giay nao) roi sang man hinh cho up may.
 */
public final class TimingFragment extends StudyFragment {

    private S08StudyoutTimingFragmentBinding binding;
    private TimingViewModel viewModel;

    public TimingFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding = S08StudyoutTimingFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(TimingViewModel.class);

        // Ghi de listener cua ScreenRegistry: van phai dieu huong sang man
        // hinh cho up may, nhung dong thoi tao phien o server.
        binding.btnStudyoutStart.setOnClickListener(v -> {
            viewModel.startOutsideStudy();
            goTo(R.id.cl_studyout_root);
        });

        onClick(binding.btnBack, this::exitToHome);

        viewModel.getError().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                Toast.makeText(requireContext(), error.getUserMessage(), Toast.LENGTH_LONG).show();
                viewModel.clearError();
            }
        });
    }
}
