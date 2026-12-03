package com.doan.studyy.features.test.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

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

import java.util.Locale;

/** Màn "Kết quả": số câu đúng/sai do server chấm (hoặc tự chấm với lượt làm lại câu sai). */
public final class TestResultsFragment extends BaseScreenFragment {

    @Nullable
    private TestDetailRemote detail;
    private boolean retaking;

    public TestResultsFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        TestSession session = TestSession.currentOrNull();
        if (session == null) {
            NavHostFragment.findNavController(this).popBackStack();
            return;
        }
        session.finish(System.currentTimeMillis());
        TestFlowViewModel viewModel = new ViewModelProvider(this).get(TestFlowViewModel.class);

        int total = session.size();
        int correct = session.correctCount();
        long sec = session.durationElapsedSeconds();

        text(view, R.id.tv_test_score_percentage, session.percent() + "%");
        text(view, R.id.tv_test_correct_count_value,
                correct + " / " + total + " câu · " + session.percent() + "%");
        text(view, R.id.tv_test_incorrect_count_value,
                (total - correct) + " / " + total + " câu");
        text(view, R.id.tv_test_duration_value,
                String.format(Locale.ROOT, "%d phút %02d giây", sec / 60, sec % 60));

        // Làm lại: tải lại đề (đủ câu hỏi) rồi mở lượt mới trên server.
        View retake = view.findViewById(R.id.btn_test_retake_test);
        retake.setOnClickListener(v -> {
            retake.setEnabled(false);
            retaking = true;
            viewModel.loadDetail(session.testId());
        });

        viewModel.getDetail().observe(getViewLifecycleOwner(), r -> {
            if (r == null) {
                return;
            }
            if (r.isError()) {
                retaking = false;
                retake.setEnabled(true);
            } else if (r.isSuccess() && r.getData() != null && retaking) {
                detail = r.getData();
                viewModel.start(detail.getId());
            }
        });
        viewModel.getStarted().observe(getViewLifecycleOwner(), r -> {
            if (r == null) {
                return;
            }
            if (r.isError()) {
                retaking = false;
                retake.setEnabled(true);
            } else if (r.isSuccess() && r.getData() != null && detail != null) {
                TestSession.start(detail, r.getData(), System.currentTimeMillis());
                viewModel.clearStarted();
                retaking = false;
                NavRoutes.navigate(NavHostFragment.findNavController(this),
                        R.id.cl_test_taking_root);
            }
        });
        TestListBinder.bindErrors(this, viewModel);
    }

    private static void text(@NonNull View root, int id, @NonNull String value) {
        View v = root.findViewById(id);
        if (v instanceof TextView) {
            ((TextView) v).setText(value);
        }
    }
}
