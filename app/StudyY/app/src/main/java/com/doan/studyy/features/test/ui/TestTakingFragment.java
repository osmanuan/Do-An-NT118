package com.doan.studyy.features.test.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.features.test.data.TestSession;
import com.doan.studyy.features.test.data.TestSession.Question;
import com.doan.studyy.features.test.viewmodel.TestFlowViewModel;

import java.util.Locale;

/**
 * Màn "Đang làm bài": một câu mỗi lần, chọn đáp án (lưu lên server ngay), đánh
 * dấu, đếm ngược. Lượt "làm lại câu sai" chạy cục bộ, không gọi server.
 */
public final class TestTakingFragment extends BaseScreenFragment {

    private static final int[] OPTION_IDS = {
            R.id.tv_test_option_a, R.id.tv_test_option_b,
            R.id.tv_test_option_c, R.id.tv_test_option_d};

    private TestSession session;
    private TestFlowViewModel viewModel;
    private View root;
    private boolean submitting;
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (root == null || session.isFinished()) {
                return;
            }
            long left = session.remainingSeconds(System.currentTimeMillis());
            showTimer(left);
            if (left == 0) {
                finishAndShowResults();
            } else {
                root.postDelayed(this, 1000);
            }
        }
    };

    public TestTakingFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        root = view;
        session = TestSession.currentOrNull();
        if (session == null) {
            // Process bị hủy giữa chừng: không còn lượt nào để làm tiếp.
            NavHostFragment.findNavController(this).popBackStack();
            return;
        }
        viewModel = new ViewModelProvider(this).get(TestFlowViewModel.class);

        for (int i = 0; i < OPTION_IDS.length; i++) {
            final int option = i;
            view.findViewById(OPTION_IDS[i]).setOnClickListener(v -> {
                int at = session.index();
                session.select(at, option);
                Question q = session.question(at);
                if (session.attemptId() != 0 && option < q.optionIds.length) {
                    viewModel.saveAnswer(session.attemptId(), q.id, q.optionIds[option]);
                }
                render();
            });
        }

        view.findViewById(R.id.btn_test_bookmark).setOnClickListener(v -> {
            session.toggleFlag(session.index());
            render();
        });

        view.findViewById(R.id.btn_test_tiep_theo).setOnClickListener(v -> {
            if (session.index() < session.size() - 1) {
                session.setIndex(session.index() + 1);
                render();
            } else {
                finishAndShowResults();
            }
        });

        viewModel.getSubmitted().observe(getViewLifecycleOwner(), r -> {
            if (r == null) {
                return;
            }
            if (r.isError()) {
                submitting = false;
            } else if (r.isSuccess() && r.getData() != null) {
                session.setResult(r.getData());
                session.finish(System.currentTimeMillis());
                viewModel.clearSubmitted();
                showResults();
            }
        });
        TestListBinder.bindErrors(this, viewModel);

        render();
        if (!session.isFinished()) {
            tick.run();
        }
    }

    @Override
    public void onDestroyView() {
        if (root != null) {
            root.removeCallbacks(tick);
        }
        root = null;
        super.onDestroyView();
    }

    private void render() {
        int i = session.index();
        Question q = session.question(i);

        text(R.id.tv_test_question_counter, "Câu " + (i + 1) + " / " + session.size());
        text(R.id.tv_test_question_number, "Câu hỏi số " + (i + 1));
        text(R.id.tv_test_question_content, q.text);
        ((ProgressBar) root.findViewById(R.id.pb_test_progress_bar))
                .setProgress((i + 1) * 100 / session.size());

        for (int k = 0; k < OPTION_IDS.length; k++) {
            TextView option = root.findViewById(OPTION_IDS[k]);
            if (k < q.options.length) {
                option.setVisibility(View.VISIBLE);
                option.setText(((char) ('A' + k)) + ". " + q.options[k]);
                option.setBackgroundResource(session.answer(i) == k
                        ? R.drawable.bg_rectangle_12radius_blue_light_stroke_blue
                        : R.drawable.bg_rectangle_12radius_white_stroke_gray_border_light);
            } else {
                option.setVisibility(View.GONE);
            }
        }

        text(R.id.btn_test_bookmark, session.isFlagged(i)
                ? "★  Bỏ đánh dấu câu hỏi" : "☆  Đánh dấu câu hỏi");
        text(R.id.btn_test_tiep_theo,
                i == session.size() - 1 ? "Nộp bài" : "Tiếp theo");
    }

    private void showTimer(long seconds) {
        text(R.id.tv_test_timer,
                String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60));
    }

    private void text(int id, String value) {
        View v = root.findViewById(id);
        if (v instanceof TextView) {
            ((TextView) v).setText(value);
        }
    }

    private void finishAndShowResults() {
        if (submitting) {
            return;
        }
        if (session.attemptId() == 0) {
            session.finish(System.currentTimeMillis());
            showResults();
            return;
        }
        submitting = true;
        viewModel.submit(session.attemptId());
    }

    private void showResults() {
        NavController controller = NavHostFragment.findNavController(this);
        NavRoutes.navigate(controller, R.id.cl_test_results_root);
    }
}
