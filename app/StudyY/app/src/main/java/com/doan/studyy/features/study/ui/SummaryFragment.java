package com.doan.studyy.features.study.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.R;
import com.doan.studyy.core.utils.DurationFormat;
import com.doan.studyy.databinding.S08StudyoutSummaryFragmentBinding;
import com.doan.studyy.features.study.viewmodel.SummaryViewModel;

/**
 * Man hinh 5/5: tong ket phien hoc ngoai app.
 *
 * <p>Chi hien so giay server da chot ({@code totalActiveSeconds}); phien da
 * ket thuc nen khong tick them.
 *
 * <p>Man hinh nay chi ghi nhan thoi gian **hoc ngoai app**. Phan "Trong ứng
 * dụng" thuoc module khac (Flashcard / Luyện đề), nen o day hien "Chưa có dữ
 * liệu" thay vi 00:00:00 — so 0 se bi hieu la "khong hoc gi trong app".
 */
public final class SummaryFragment extends StudyFragment {

    private S08StudyoutSummaryFragmentBinding binding;
    private SummaryViewModel viewModel;

    public SummaryFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding = S08StudyoutSummaryFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(SummaryViewModel.class);

        // Da ket thuc: khong con gi de tick hay heartbeat.
        viewModel.settleAfterFinish();

        binding.tvStudyoutTotalTimeValue.setText(DurationFormat.summaryDuration(0L));
        binding.tvStudyoutOutsideDuration.setText(DurationFormat.summaryDuration(0L));
        binding.tvStudyoutInAppDuration.setText(R.string.tv_studyout_summary_no_data);

        viewModel.getSession().observe(getViewLifecycleOwner(), session -> {
            if (session == null) {
                return;
            }
            long total = session.getTotalActiveSeconds();
            binding.tvStudyoutTotalTimeValue.setText(DurationFormat.summaryDuration(total));
            binding.tvStudyoutOutsideDuration.setText(DurationFormat.summaryDuration(total));
        });

        View.OnClickListener finishToHome = v -> exitToHome();
        binding.btnStudyoutComplete.setOnClickListener(finishToHome);
        onClick(binding.btnBack, this::exitToHome);

        viewModel.getError().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                Toast.makeText(requireContext(), error.getUserMessage(), Toast.LENGTH_LONG).show();
                viewModel.clearError();
            }
        });
    }
}
