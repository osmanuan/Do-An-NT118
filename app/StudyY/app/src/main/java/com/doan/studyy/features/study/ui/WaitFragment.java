package com.doan.studyy.features.study.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.R;
import com.doan.studyy.databinding.S08StudyoutWaitFragmentBinding;
import com.doan.studyy.features.study.sensor.FaceDownDetector;
import com.doan.studyy.features.study.viewmodel.WaitViewModel;

/**
 * Man hinh 2/5: cho nguoi dung up dien thoai xuong.
 *
 * <p>Cam bien chi bat trong {@code onResume} va tat trong {@code onPause} de
 * khong ton pin khi man hinh bi che. Khi phat hien up may, bao server
 * {@code face-down} roi sang man hinh dang hoc ngay — khong cho response, vi
 * nguoi dung da up may xuong va khong nhin man hinh nua.
 */
public final class WaitFragment extends StudyFragment {

    private S08StudyoutWaitFragmentBinding binding;
    private WaitViewModel viewModel;
    private FaceDownDetector detector;
    private boolean navigating;

    public WaitFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding = S08StudyoutWaitFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(WaitViewModel.class);

        // Dam bao co phien WAITING: neu vao thang man hinh nay (back, hoac mo
        // lai app) thi van phai co phien de goi face-down.
        viewModel.prepare();

        // App co the bi kill trong luc dang hoc: phien con STUDYING o server
        // thi vao thang man hinh dang hoc thay vi bat up may lan nua.
        viewModel.getSession().observe(getViewLifecycleOwner(), session -> {
            if (session == null || navigating) {
                return;
            }
            if (session.getStatus().isCounting()) {
                navigating = true;
                goTo(R.id.cl_studyout_studying_root);
            } else if (session.isFinished()) {
                // Phien da bi server dong (job quet thay app chet): xem lai
                // thoi gian da ghi nhan thay vi im lang.
                navigating = true;
                goTo(R.id.cl_studyout_summary_root);
            }
        });

        binding.btnStudyoutExit.setOnClickListener(v -> {
            viewModel.finish();
            exitToHome();
        });

        onClick(binding.btnBack, this::exitToHome);

        viewModel.getError().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                Toast.makeText(requireContext(), error.getUserMessage(), Toast.LENGTH_LONG).show();
                viewModel.clearError();
            }
        });

        detector = new FaceDownDetector(requireContext(), new FaceDownDetector.Listener() {
            @Override
            public void onFaceDown() {
                if (!isAdded() || navigating) {
                    return;
                }
                navigating = true;
                viewModel.faceDown();
                goTo(R.id.cl_studyout_studying_root);
            }

            @Override
            public void onFaceUp() {
                // Dang cho up may: nhac len thi khong co gi thay doi.
            }
        });

        if (!detector.isAvailable()) {
            Toast.makeText(
                    requireContext(),
                    R.string.tv_studyout_sensor_unavailable,
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (detector != null) {
            detector.start();
        }
    }

    @Override
    public void onPause() {
        if (detector != null) {
            detector.stop();
        }
        super.onPause();
    }
}
