package com.doan.studyy.features.test.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.features.test.data.TestSession;
import com.doan.studyy.features.test.data.TestSession.Question;

import java.util.List;

/** Màn "Câu đánh dấu": liệt kê các câu đã đánh dấu, bấm để mở lại đúng câu đó. */
public final class TestBookmarkedFragment extends BaseScreenFragment {

    public TestBookmarkedFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        TestSession session = TestSession.current();
        List<Integer> flagged = session.flaggedIndexes();

        ((TextView) view.findViewById(R.id.tv_test_bookmarked_count))
                .setText("☆ " + flagged.size() + " CÂU ĐÁNH DẤU");

        LinearLayout list = view.findViewById(R.id.ll_test_bookmarked_list);
        // Bản Figma có sẵn một dòng mẫu; bỏ đi để chỉ hiện dữ liệu thật.
        View sample = view.findViewById(R.id.v_test_bookmarked_item);
        if (sample != null) {
            list.removeView(sample);
        }
        view.findViewById(R.id.tv_test_empty_bookmarked)
                .setVisibility(flagged.isEmpty() ? View.VISIBLE : View.GONE);

        LayoutInflater inflater = LayoutInflater.from(view.getContext());
        for (int i : flagged) {
            Question q = session.question(i);
            View row = inflater.inflate(R.layout.s04_test_bookmarked_item, list, false);
            ((TextView) row.findViewById(R.id.tv_test_bookmarked_title))
                    .setText("Câu " + (i + 1));
            ((TextView) row.findViewById(R.id.tv_test_bookmarked_subtitle)).setText(q.text);
            row.setOnClickListener(v -> {
                session.setIndex(i);
                NavRoutes.navigate(NavHostFragment.findNavController(this),
                        R.id.cl_test_taking_root);
            });
            ViewGroup.MarginLayoutParams lp = new ViewGroup.MarginLayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = (int) (8 * view.getResources().getDisplayMetrics().density);
            list.addView(row, lp);
        }
    }
}
