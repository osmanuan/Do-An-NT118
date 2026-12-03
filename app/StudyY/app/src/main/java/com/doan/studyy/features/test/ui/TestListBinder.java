package com.doan.studyy.features.test.ui;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.data.model.TestAttemptMineRemote;
import com.doan.studyy.data.model.TestSummaryRemote;
import com.doan.studyy.features.test.data.TestSession;
import com.doan.studyy.features.test.viewmodel.TestFlowViewModel;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Dùng chung cho ba tab Khám phá / Bài của tôi / Đã làm. Cả ba màn cùng inflate
 * {@code s04_test_base_fragment}, trong đó có đủ ba trang tab; mỗi màn chỉ hiện
 * trang của mình và đổ danh sách lấy từ server vào đó.
 */
final class TestListBinder {

    static final int EXPLORE = 0;
    static final int MINE = 1;
    static final int COMPLETED = 2;

    private static final int[] TAB_IDS = {
            R.id.tv_test_explore_2, R.id.btn_test_my_tests_2, R.id.btn_test_completed_4};
    private static final int[] EMPTY_IDS = {
            R.id.tv_test_empty_tests_message, R.id.tv_test_empty, R.id.tv_test_empty_completed_tests};

    private TestListBinder() {
    }

    /** Một dòng trong danh sách. {@code openable} false với đề nháp (chưa có trang chi tiết công khai). */
    static final class Row {
        final long testId;
        final String title;
        final String subtitle;
        final String code;
        final boolean openable;

        Row(long testId, @NonNull String title, @NonNull String subtitle,
            @NonNull String code, boolean openable) {
            this.testId = testId;
            this.title = title;
            this.subtitle = subtitle;
            this.code = code;
            this.openable = openable;
        }
    }

    static final class Binder {
        private final Fragment fragment;
        private final View view;
        private final LinearLayout list;
        private final View empty;
        private List<Row> rows = new ArrayList<>();

        Binder(Fragment fragment, View view, LinearLayout list, View empty) {
            this.fragment = fragment;
            this.view = view;
            this.list = list;
            this.empty = empty;
        }

        void setRows(@NonNull List<Row> value) {
            rows = value;
            render();
        }

        void render() {
            if (list == null) {
                return;
            }
            EditText search = view.findViewById(R.id.et_test_test_search_2);
            String q = search == null ? ""
                    : search.getText().toString().trim().toLowerCase(Locale.ROOT);

            list.removeAllViews();
            LayoutInflater inflater = LayoutInflater.from(list.getContext());
            int gap = (int) (8 * list.getResources().getDisplayMetrics().density);
            int shown = 0;

            for (Row row : rows) {
                if (!q.isEmpty() && !row.title.toLowerCase(Locale.ROOT).contains(q)) {
                    continue;
                }
                View item = inflater.inflate(R.layout.s04_test_box_item, list, false);
                ((TextView) item.findViewById(R.id.tv_test_item)).setText(row.title);
                ((TextView) item.findViewById(R.id.tv_test_item_2)).setText(row.subtitle);

                LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) item.getLayoutParams();
                lp.bottomMargin = gap;
                item.setLayoutParams(lp);

                item.setOnClickListener(v -> {
                    if (!row.openable) {
                        Toast.makeText(v.getContext(),
                                "Đề này chưa xuất bản nên chưa xem chi tiết được.",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                    TestSession.select(row.testId);
                    NavRoutes.navigate(NavHostFragment.findNavController(fragment),
                            R.id.cl_test_details_root);
                });
                View share = item.findViewById(R.id.btn_test_share);
                if (share != null) {
                    share.setOnClickListener(v -> Toast.makeText(v.getContext(),
                            row.code.isEmpty() ? "Đề chưa có mã" : "Mã đề: " + row.code,
                            Toast.LENGTH_SHORT).show());
                }
                list.addView(item);
                shown++;
            }

            if (empty != null) {
                empty.setVisibility(shown == 0 ? View.VISIBLE : View.GONE);
            }
        }
    }

    @NonNull
    static Binder bind(@NonNull Fragment fragment, @NonNull View view, int tab) {
        ViewGroup content = view.findViewById(R.id.fl_test_content);
        if (content == null || content.getChildCount() <= tab) {
            return new Binder(fragment, view, null, null);
        }

        for (int i = 0; i < content.getChildCount(); i++) {
            content.getChildAt(i).setVisibility(i == tab ? View.VISIBLE : View.GONE);
        }
        styleTabs(view, tab);

        View page = content.getChildAt(tab);
        Binder binder = new Binder(fragment, view,
                page.findViewById(R.id.ll_test_list), page.findViewById(EMPTY_IDS[tab]));
        binder.render();

        EditText search = view.findViewById(R.id.et_test_test_search_2);
        if (search != null) {
            search.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                }

                @Override
                public void afterTextChanged(Editable s) {
                    binder.render();
                }
            });
        }
        return binder;
    }

    private static void styleTabs(@NonNull View view, int selected) {
        for (int i = 0; i < TAB_IDS.length; i++) {
            View tab = view.findViewById(TAB_IDS[i]);
            if (!(tab instanceof TextView)) {
                continue;
            }
            boolean on = i == selected;
            tab.setBackgroundResource(on
                    ? R.drawable.bg_rectangle_13radius_blue_light
                    : R.drawable.bg_rectangle_13radius_white);
            ((TextView) tab).setTextColor(ContextCompat.getColor(view.getContext(),
                    on ? R.color.study_blue : R.color.study_muted));
        }
    }

    @NonNull
    static String info(int questionCount, int durationSeconds) {
        return questionCount + " câu · " + Math.max(1, durationSeconds / 60) + " phút";
    }

    @NonNull
    static List<Row> fromTests(@NonNull List<TestSummaryRemote> tests) {
        List<Row> out = new ArrayList<>();
        for (TestSummaryRemote t : tests) {
            boolean published = !TestSummaryRemote.DRAFT.equals(t.getStatus());
            String subtitle = info(t.getQuestionCount(), t.getDurationSeconds())
                    + (published ? "" : " · Bản nháp");
            out.add(new Row(t.getId(), t.getTitle(), subtitle, t.getCode(), published));
        }
        return out;
    }

    @NonNull
    static List<Row> fromAttempts(@NonNull List<TestAttemptMineRemote> attempts) {
        List<Row> out = new ArrayList<>();
        for (TestAttemptMineRemote a : attempts) {
            out.add(new Row(a.getTestId(), a.getTitle(),
                    "Điểm " + a.getPercent() + "% · " + a.getCorrectCount() + "/"
                            + a.getTotalQuestions() + " câu đúng", "", true));
        }
        return out;
    }

    /** Báo lỗi mạng bằng Toast, rồi xóa để không hiện lại khi Fragment tạo lại view. */
    static void bindErrors(@NonNull Fragment fragment, @NonNull TestFlowViewModel viewModel) {
        viewModel.getError().observe(fragment.getViewLifecycleOwner(), error -> {
            if (error != null) {
                Toast.makeText(fragment.requireContext(), error.getUserMessage(),
                        Toast.LENGTH_LONG).show();
                viewModel.clearError();
            }
        });
    }
}
