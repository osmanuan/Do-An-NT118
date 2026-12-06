package com.doan.studyy.features.home.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.features.mission.ui.GoalsSheetFragment;

/**
 * Man hinh "Xem tat ca" — danh sach day du tien ich hoc tap cua Trang chu.
 *
 * <h3>Vi sao khong ke thua {@link HomeFragment}</h3>
 * <p>Truoc day lop nay {@code extends HomeFragment}. Nhung {@code HomeFragment}
 * gan cung layout cua Trang chu qua
 * {@code S02HomeFragmentBinding.bind(view)} trong {@code onViewCreated}. Lop
 * con goi {@code super.onViewCreated(...)} nen no chay binding do tren layout
 * cua **man "Xem tat ca"** — layout khong co {@code btn_home_avatar} — va nem:
 * <pre>
 * NullPointerException: Missing required view with ID:
 *     com.doan.studyy:id/btn_home_avatar
 *     at S02HomeFragmentBinding.bind(S02HomeFragmentBinding.java:283)
 *     at HomeFragment.onViewCreated(HomeFragment.java:27)
 *     at AllFragment.onViewCreated(AllFragment.java:23)
 * </pre>
 * <p>App chet ngay khi bam "Xem tat ca".
 *
 * <p>Hai man khong chia se hanh vi nao: Home co timer/thong ke va the "Sap
 * dien ra", con man nay chi la danh sach tinh cac loi tat. Ke thua chi mang
 * theo binding sai, nen lop nay ke thua {@link BaseScreenFragment} truc tiep —
 * no tu inflate layout theo {@code screen_registry.json} va tu gan route theo
 * danh sach nut trong layout.
 */
public final class AllFragment extends BaseScreenFragment {

    public AllFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // BaseScreenFragment da inflate layout va gan route; rieng "Muc tieu" mo ngan keo.
        View goals = view.findViewById(com.doan.studyy.R.id.btn_home_goals);
        if (goals != null) {
            goals.setOnClickListener(v -> GoalsSheetFragment.show(this));
        }
    }
}