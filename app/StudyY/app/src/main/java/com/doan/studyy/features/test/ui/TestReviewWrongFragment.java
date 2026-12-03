package com.doan.studyy.features.test.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.RecyclerView;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.data.model.TestReviewRemote;
import com.doan.studyy.features.test.data.TestSession;
import com.doan.studyy.features.test.data.TestSession.Question;
import com.doan.studyy.features.test.viewmodel.TestFlowViewModel;

import java.util.ArrayList;
import java.util.List;

/**
 * Màn "Xem lại câu sai": đáp án bạn chọn, đáp án đúng, và nút làm lại các câu sai.
 * Lượt của server lấy từ {@code /attempts/{id}/review?filter=wrong}; lượt làm lại
 * câu sai (cục bộ) tự đối chiếu vì đã biết đáp án đúng.
 */
public final class TestReviewWrongFragment extends BaseScreenFragment {

    private TestSession session;
    private final List<String[]> items = new ArrayList<>();
    private final List<Question> wrongQuestions = new ArrayList<>();

    public TestReviewWrongFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        session = TestSession.currentOrNull();
        if (session == null) {
            NavHostFragment.findNavController(this).popBackStack();
            return;
        }

        RecyclerView list = view.findViewById(R.id.rv_test_wrong_list);
        Adapter adapter = new Adapter(items);
        list.setAdapter(adapter);

        View retry = view.findViewById(R.id.btn_test_retry_wrong);
        retry.setOnClickListener(v -> {
            if (wrongQuestions.isEmpty()) {
                return;
            }
            TestSession.startRetry(session, new ArrayList<>(wrongQuestions),
                    System.currentTimeMillis());
            NavRoutes.navigate(NavHostFragment.findNavController(this),
                    R.id.cl_test_taking_root);
        });

        if (session.attemptId() == 0) {
            fillLocal();
            show(view, adapter);
            return;
        }

        TestFlowViewModel viewModel = new ViewModelProvider(this).get(TestFlowViewModel.class);
        viewModel.getReview().observe(getViewLifecycleOwner(), r -> {
            if (r != null && r.isSuccess() && r.getData() != null) {
                fillRemote(r.getData());
                show(view, adapter);
            }
        });
        TestListBinder.bindErrors(this, viewModel);
        viewModel.loadReview(session.attemptId(), "wrong");
    }

    private void fillLocal() {
        items.clear();
        wrongQuestions.clear();
        for (int i : session.wrongIndexes()) {
            Question q = session.question(i);
            int picked = session.answer(i);
            String yours = picked < 0 ? "Bạn chưa trả lời" : "Bạn chọn: " + q.options[picked];
            String right = q.correct >= 0 ? "\nĐáp án đúng: " + q.options[q.correct] : "";
            items.add(new String[]{"Câu " + (i + 1) + ": " + q.text, yours + right});
            wrongQuestions.add(q);
        }
    }

    private void fillRemote(@NonNull TestReviewRemote review) {
        items.clear();
        wrongQuestions.clear();
        for (TestReviewRemote.Question rq : review.getQuestions()) {
            List<TestReviewRemote.Option> opts = rq.getOptions();
            String[] texts = new String[opts.size()];
            long[] ids = new long[opts.size()];
            int correct = -1;
            String picked = null;
            String right = "";
            for (int k = 0; k < opts.size(); k++) {
                TestReviewRemote.Option o = opts.get(k);
                texts[k] = o.getContent();
                ids[k] = o.getId();
                if (o.isCorrect()) {
                    correct = k;
                    right = o.getContent();
                }
                if (o.isSelected()) {
                    picked = o.getContent();
                }
            }
            int number = numberOf(rq.getQuestionId());
            items.add(new String[]{
                    "Câu " + number + ": " + rq.getContent(),
                    (picked == null ? "Bạn chưa trả lời" : "Bạn chọn: " + picked)
                            + "\nĐáp án đúng: " + right});
            wrongQuestions.add(new Question(rq.getQuestionId(), rq.getContent(), texts, ids, correct));
        }
    }

    /** Số thứ tự câu theo thứ tự của đề (đúng cả khi bộ lọc bỏ bớt câu). */
    private int numberOf(long questionId) {
        for (int i = 0; i < session.size(); i++) {
            if (session.question(i).id == questionId) {
                return i + 1;
            }
        }
        return items.size() + 1;
    }

    private void show(@NonNull View view, @NonNull Adapter adapter) {
        ((TextView) view.findViewById(R.id.tv_test_review_count))
                .setText(items.size() + " CÂU CẦN ÔN LẠI");
        view.findViewById(R.id.tv_test_empty_wrong)
                .setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        view.findViewById(R.id.btn_test_retry_wrong)
                .setVisibility(items.isEmpty() ? View.GONE : View.VISIBLE);
        adapter.notifyDataSetChanged();
    }

    private static final class Adapter extends RecyclerView.Adapter<Adapter.Holder> {

        private final List<String[]> rows;

        Adapter(List<String[]> rows) {
            this.rows = rows;
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View item = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.s04_test_wrong_item, parent, false);
            return new Holder(item);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder h, int position) {
            String[] row = rows.get(position);
            h.title.setText(row[0]);
            h.details.setText(row[1]);
        }

        @Override
        public int getItemCount() {
            return rows.size();
        }

        static final class Holder extends RecyclerView.ViewHolder {
            final TextView title;
            final TextView details;

            Holder(@NonNull View itemView) {
                super(itemView);
                title = itemView.findViewById(R.id.tv_test_wrong_item_title);
                details = itemView.findViewById(R.id.tv_test_wrong_item_details);
            }
        }
    }
}
