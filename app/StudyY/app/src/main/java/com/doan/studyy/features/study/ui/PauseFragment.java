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
import com.doan.studyy.databinding.S08StudyoutPauseFragmentBinding;
import com.doan.studyy.features.study.sensor.FaceDownDetector;
import com.doan.studyy.features.study.viewmodel.PauseViewModel;

/**
 * Man hinh 4/5: nguoi dung vua nhac may len, dong ho dung yen.
 *
 * <p>Up may lai thi tiep tuc tinh gio; bam "Kết thúc học ngoài app" thi chot
 * phien va sang man hinh tong ket.
 */
public final class PauseFragment extends StudyFragment {

    private S08StudyoutPauseFragmentBinding binding;
    private PauseViewModel viewModel;
    private FaceDownDetector detector;
    private boolean navigating;

    public PauseFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding = S08StudyoutPauseFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(PauseViewModel.class);

        binding.tvStudyoutPauseTimer.setText(DurationFormat.clock(0L));

        // Tam dung thi khong tick: hien dung so giay server da chot.
        viewModel.getDisplaySeconds().observe(getViewLifecycleOwner(), seconds ->
                binding.tvStudyoutPauseTimer.setText(
                        DurationFormat.clock(seconds == null ? 0L : seconds)));

        binding.btnStudyoutFinish.setOnClickListener(v -> {
            if (navigating) {
                return;
            }
            navigating = true;
            viewModel.finish();
            goTo(R.id.cl_studyout_summary_root);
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
                // Dang tam dung: nhac len khong doi trang thai.
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        navigating = false;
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
