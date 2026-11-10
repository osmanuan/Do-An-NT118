package com.doan.studyy.features.study.ui;

import android.view.View;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.features.study.data.StudySessionController;

/**
 * Lop cha cua 5 man hinh hoc ngoai app.
 *
 * <p>Chung mot {@link StudySessionController} de phien hoc, dong ho dem va
 * heartbeat khong bi mat khi chuyen man hinh. Cung cap hai thao tac dieu huong
 * ma luong nay can: toi man hinh tiep theo (khong cho back ve man hinh da qua)
 * va thoat han ve trang chu.
 */
public abstract class StudyFragment extends BaseScreenFragment {

    public StudyFragment() {
    }

    @NonNull
    protected StudySessionController controller() {
        return StudySessionController.get();
    }

    @NonNull
    protected NavController nav() {
        return NavHostFragment.findNavController(this);
    }

    /**
     * Di toi man hinh tiep theo va **bo man hinh hien tai** khoi back stack.
     *
     * <p>Neu khong pop, nguoi dung bam Back o man "dang hoc" se quay ve man
     * "cho up may" va luong bi roi vao trang thai khong ro rang.
     */
    protected void goTo(@IdRes int destinationId) {
        NavController controller = nav();
        NavOptions options = new NavOptions.Builder()
                .setPopUpTo(controller.getCurrentDestination() == null
                        ? R.id.studyout_nav
                        : controller.getCurrentDestination().getId(), true)
                .setEnterAnim(R.anim.slide_in_right)
                .setExitAnim(R.anim.slide_out_left)
                .setPopEnterAnim(R.anim.slide_in_left)
                .setPopExitAnim(R.anim.slide_out_right)
                .build();
        NavRoutes.navigate(controller, destinationId, options);
    }

    /**
     * Thoat han khoi luong hoc ngoai app, ve trang chu.
     *
     * <p>Phai bo **ca** {@code studyout_nav} khoi back stack: neu chi navigate
     * toi {@code cl_home_root} thi Back tu trang chu se quay lai man hinh dang
     * hoc. {@link NavRoutes#exitTo} lo ca hai truong hop (trang chu con duoi
     * stack, hoac mo app thang vao luong nay).
     */
    protected void exitToHome() {
        NavRoutes.exitTo(nav(), R.id.cl_home_root, R.id.studyout_nav);
    }

    /** Gan listener, bo qua neu view khong ton tai (layout co the thieu nut). */
    protected static void onClick(@Nullable View view, @NonNull Runnable action) {
        if (view != null) {
            view.setOnClickListener(v -> action.run());
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable android.os.Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
    }
}