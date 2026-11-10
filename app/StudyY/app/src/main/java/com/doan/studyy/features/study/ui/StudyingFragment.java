package com.doan.studyy.features.study.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.R;
import com.doan.studyy.core.utils.DurationFormat;
import com.doan.studyy.databinding.S08StudyoutStudyingFragmentBinding;
import com.doan.studyy.features.study.sensor.FaceDownDetector;
import com.doan.studyy.features.study.viewmodel.StudyingViewModel;

/**
 * Man hinh 3/5: dong ho dang chay, dien thoai dang up xuong.
 *
 * <p>Dong ho chi hien so giay do server tinh cong phan troi qua ke tu
 * {@code serverTime} — xem {@code StudySession#projectSecondsAt(long)}.
 *
 * <p>Nguoi dung nhac may len thi server chot gio ({@code pick-up}) va app sang
 * man hinh tam dung. Neu phien bi server dong (job quet thay app chet) thi
 * khong con gi de dem, dua thang ve man hinh tong ket.
 */
public final class StudyingFragment extends StudyFragment {

    private S08StudyoutStudyingFragmentBinding binding;
    private StudyingViewModel viewModel;
    private FaceDownDetector detector;
    private boolean navigating;

    public StudyingFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding = S08StudyoutStudyingFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(StudyingViewModel.class);

        binding.btnStudyoutStudyingTimer.setText(DurationFormat.clock(0L));

        viewModel.getDisplaySeconds().observe(getViewLifecycleOwner(), seconds ->
                binding.btnStudyoutStudyingTimer.setText(
                        DurationFormat.clock(seconds == null ? 0L : seconds)));

        // Back = nhac may len: dung dong ho truoc khi roi man hinh, neu khong
        // server van tinh gio trong khi nguoi dung da thoat.
        onClick(binding.btnBack, this::pauseAndGoToPause);

        requireActivity().getOnBackPressedDispatcher().addCallback(
                getViewLifecycleOwner(),
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        pauseAndGoToPause();
                    }
                }
        );

        viewModel.getError().observe(getViewLifecycleOwner(), error -> {
            if (error == null) {
                return;
            }
            Toast.makeText(requireContext(), error.getUserMessage(), Toast.LENGTH_LONG).show();
            viewModel.clearError();
            // 401/404: phien khong con ton tai o server, khong the dem tiep.
            if (error.getKind() == com.doan.studyy.core.network.ApiException.Kind.UNAUTHORIZED
                    || error.getKind() == com.doan.studyy.core.network.ApiException.Kind.NOT_FOUND) {
                exitToHome();
            }
        });

        detector = new FaceDownDetector(requireContext(), new FaceDownDetector.Listener() {
            @Override
            public void onFaceDown() {
                // Van dang up may: khong lam gi.
            }

            @Override
            public void onFaceUp() {
                if (!isAdded()) {
                    return;
                }
                pauseAndGoToPause();
            }
        });
    }

    private void pauseAndGoToPause() {
        if (navigating) {
            return;
        }
        navigating = true;
        viewModel.pickUp();
        goTo(R.id.cl_studyout_pause_root);
    }

    @Override
    public void onResume() {
        super.onResume();
        navigating = false;

        if (detector != null) {
            // Man hinh co the duoc mo lai sau khi app bi kill: doc lai so giay
            // server da tinh thay vi hien 00:00:00. Ham tu bo qua khi phien
            // dang chay hoac dang tao (tranh xoa mat phien vua tao).
            viewModel.refreshActiveIfIdle();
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
