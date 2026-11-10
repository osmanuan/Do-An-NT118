package com.doan.studyy.core.navigation;

import android.animation.ValueAnimator;
import android.graphics.Typeface;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.interpolator.view.animation.FastOutSlowInInterpolator;
import androidx.navigation.NavController;

import com.doan.studyy.MainActivity;
import com.doan.studyy.R;

/**
 * Quan ly hieu ung vien thuoc (pill indicator) di chuyen muot ma tren thanh Bottom Navigation Bar
 * va dong bo trang thai lua chon tab voi Navigation Component.
 */
public class BottomNavAnimator {

    public static final int TAB_HOME = 0;
    public static final int TAB_FLASHCARD = 1;
    public static final int TAB_EXAM = 2;
    public static final int TAB_GROUP = 3;
    public static final int TAB_COUNT = 4;
    public static final int TAB_NONE = -1;

    public static final int DEST_HOME = R.id.cl_home_root;
    public static final int DEST_FLASHCARD = R.id.cl_flashcard_lib_root;
    public static final int DEST_EXAM = R.id.screen_root_422_983;
    public static final int DEST_GROUP = R.id.cl_group_rooms_root;

    private static final int COLOR_INACTIVE = 0xFF5F6B84; // #ff5f6b84
    private static final long ANIMATION_DURATION_MS = 280L;

    private final View bottomNavView;
    private final View indicator;
    private final TextView[] tabViews = new TextView[TAB_COUNT];
    private final int[] destIds = new int[TAB_COUNT];
    private final int colorActive;

    private NavController navController;
    private ValueAnimator currentAnimator;
    private int currentTabIndex = TAB_NONE;
    private boolean isDestroyed = false;

    private View.OnLayoutChangeListener layoutChangeListener;
    private NavController.OnDestinationChangedListener destinationListener;

    public BottomNavAnimator(@NonNull View bottomNavView) {
        this(bottomNavView, null);
    }

    public BottomNavAnimator(@NonNull View bottomNavView, @Nullable NavController navController) {
        this.bottomNavView = bottomNavView;
        this.indicator = bottomNavView.findViewById(R.id.nav_indicator);
        this.colorActive = ContextCompat.getColor(bottomNavView.getContext(), R.color.study_blue);

        tabViews[TAB_HOME] = bottomNavView.findViewById(R.id.nav_btn_home);
        tabViews[TAB_FLASHCARD] = bottomNavView.findViewById(R.id.nav_btn_flashcard);
        tabViews[TAB_EXAM] = bottomNavView.findViewById(R.id.nav_btn_exam);
        tabViews[TAB_GROUP] = bottomNavView.findViewById(R.id.nav_btn_group);

        destIds[TAB_HOME] = DEST_HOME;
        destIds[TAB_FLASHCARD] = DEST_FLASHCARD;
        destIds[TAB_EXAM] = DEST_EXAM;
        destIds[TAB_GROUP] = DEST_GROUP;

        // Dang ky click listeners cho cac tab
        setupTabClicks();

        // Xu ly layout timing: Dam bao pill indicator nam dung vi tri ngay ca khi view chua do xong width/left
        layoutChangeListener = (v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            if (isDestroyed) return;
            if (currentTabIndex >= 0 && currentTabIndex < TAB_COUNT) {
                snapIndicatorToTab(currentTabIndex);
            }
        };
        bottomNavView.addOnLayoutChangeListener(layoutChangeListener);

        // Khoi tao tab mac dinh la HOME
        setSelectedTab(TAB_HOME, false);

        if (navController != null) {
            attachNavController(navController);
        }
    }

    /**
     * Gan NavController de dong bo trang thai khi chuyen man hinh va tu dong dieu huong khi click tab.
     */
    public void attachNavController(@NonNull NavController controller) {
        if (this.navController == controller) {
            return;
        }
        if (this.navController != null && destinationListener != null) {
            this.navController.removeOnDestinationChangedListener(destinationListener);
        }
        this.navController = controller;

        destinationListener = (ctrl, destination, arguments) -> {
            if (isDestroyed) return;
            int tabIndex = getTabForDestination(destination.getId());
            if (tabIndex != TAB_NONE) {
                setSelectedTab(tabIndex, true);
            }
        };
        this.navController.addOnDestinationChangedListener(destinationListener);

        // Kiem tra man hinh hien tai cua NavController
        if (controller.getCurrentDestination() != null) {
            int currentDest = controller.getCurrentDestination().getId();
            int tabIndex = getTabForDestination(currentDest);
            if (tabIndex != TAB_NONE) {
                setSelectedTab(tabIndex, false);
            }
        }
    }

    private void setupTabClicks() {
        for (int i = 0; i < TAB_COUNT; i++) {
            final int tabIndex = i;
            TextView tabView = tabViews[i];
            if (tabView != null) {
                tabView.setOnClickListener(v -> onTabClicked(tabIndex));
            }
        }
    }

    /**
     * Xu ly khi nguoi dung nhan vao mot tab.
     */
    public void onTabClicked(int tabIndex) {
        if (tabIndex < 0 || tabIndex >= TAB_COUNT || isDestroyed) {
            return;
        }

        if (currentTabIndex == tabIndex) {
            return;
        }

        if (navController != null) {
            int targetDestId = destIds[tabIndex];
            NavRoutes.navigate(navController, targetDestId);
        }

        setSelectedTab(tabIndex, true);
    }

    /**
     * Chuyen tab va chay animation cho vien thuoc indicator.
     *
     * @param tabIndex Chi so tab (0..3)
     * @param animate  Co chay hieu ung di chuyen muot ma hay khong
     */
    public void setSelectedTab(int tabIndex, boolean animate) {
        if (tabIndex < 0 || tabIndex >= TAB_COUNT || isDestroyed) {
            return;
        }

        int previousTab = currentTabIndex;
        currentTabIndex = tabIndex;

        // Cap nhat mau sac va textStyle (bold / normal) cho cac tab
        updateTabsVisual(tabIndex);

        TextView tabView = tabViews[tabIndex];
        if (tabView == null || indicator == null) {
            return;
        }

        // Neu view chua layout xong (width == 0), hoan viec can chinh lai sau khi view san sang
        if (tabView.getWidth() == 0 || indicator.getWidth() == 0) {
            bottomNavView.post(() -> {
                if (!isDestroyed && currentTabIndex == tabIndex) {
                    snapIndicatorToTab(tabIndex);
                }
            });
            return;
        }

        float targetX = calculateTargetX(tabIndex);

        if (!animate || previousTab == TAB_NONE) {
            if (currentAnimator != null && currentAnimator.isRunning()) {
                currentAnimator.cancel();
            }
            indicator.setTranslationX(targetX);
            return;
        }

        // Neu da o dung vi tri dich thi khong can animate
        if (Math.abs(indicator.getTranslationX() - targetX) < 1f) {
            return;
        }

        // Huy animation cu neu dang chay
        if (currentAnimator != null && currentAnimator.isRunning()) {
            currentAnimator.cancel();
        }

        float startX = indicator.getTranslationX();
        ValueAnimator animator = ValueAnimator.ofFloat(startX, targetX);
        animator.setDuration(ANIMATION_DURATION_MS);
        animator.setInterpolator(new FastOutSlowInInterpolator());
        animator.addUpdateListener(animation -> {
            if (!isDestroyed && indicator != null) {
                float value = (Float) animation.getAnimatedValue();
                indicator.setTranslationX(value);
            }
        });
        currentAnimator = animator;
        animator.start();
    }

    public void setSelectedTab(int tabIndex) {
        setSelectedTab(tabIndex, true);
    }

    /**
     * Di chuyen indicator toi tab tuong ung voi destinationId (khi NavController chuyen man hinh).
     *
     * @return true neu destinationId thuoc mot trong cac tab cua bottom bar
     */
    public boolean animateToTab(@IdRes int destinationId) {
        int tabIndex = getTabForDestination(destinationId);
        if (tabIndex != TAB_NONE) {
            setSelectedTab(tabIndex, true);
            return true;
        }
        return false;
    }

    /**
     * Tinh toan toa do X can giua vien thuoc theo tab:
     * targetX = tabView.getLeft() + (tabView.getWidth() - indicator.getWidth()) / 2f
     */
    private float calculateTargetX(int tabIndex) {
        TextView tabView = tabViews[tabIndex];
        if (tabView == null || indicator == null) {
            return 0f;
        }
        return tabView.getLeft() + (tabView.getWidth() - indicator.getWidth()) / 2f;
    }

    private void snapIndicatorToTab(int tabIndex) {
        if (tabIndex < 0 || tabIndex >= TAB_COUNT || indicator == null) {
            return;
        }
        TextView tab = tabViews[tabIndex];
        if (tab == null || tab.getWidth() == 0 || indicator.getWidth() == 0) {
            return;
        }
        if (currentAnimator != null && currentAnimator.isRunning()) {
            currentAnimator.cancel();
        }
        float targetX = calculateTargetX(tabIndex);
        indicator.setTranslationX(targetX);
    }

    /**
     * Doi trang thai visual cua cac tab TextView:
     * - Tab active: text color @color/study_blue, text style bold.
     * - Tab inactive: text color #ff5f6b84, text style normal.
     */
    private void updateTabsVisual(int selectedIndex) {
        for (int i = 0; i < TAB_COUNT; i++) {
            TextView tabView = tabViews[i];
            if (tabView == null) continue;

            boolean isSelected = (i == selectedIndex);
            tabView.setTextColor(isSelected ? colorActive : COLOR_INACTIVE);

            Typeface currentTf = tabView.getTypeface();
            int style = isSelected ? Typeface.BOLD : Typeface.NORMAL;
            if (currentTf != null) {
                tabView.setTypeface(Typeface.create(currentTf, style), style);
            } else {
                tabView.setTypeface(null, style);
            }
        }
    }

    /**
     * Tra ve tab index tuong ung voi destinationId trong Navigation Graph.
     */
    public static int getTabForDestination(@IdRes int destinationId) {
        // Tab 0: Home / Trang chu
        if (destinationId == R.id.cl_home_root || destinationId == R.id.cl_home_view_all_root) {
            return TAB_HOME;
        }

        // Tab 1: Flashcard
        if (destinationId == R.id.cl_flashcard_lib_root
                || destinationId == R.id.cl_flashcard_create_root
                || destinationId == R.id.cl_flashcard_import_root
                || destinationId == R.id.cl_flashcard_set_root
                || destinationId == R.id.cl_flashcard_front_root
                || destinationId == R.id.cl_flashcard_back_root) {
            return TAB_FLASHCARD;
        }

        // Tab 2: Luyen de / Test
        if (destinationId == R.id.screen_root_422_983
                || destinationId == R.id.screen_root_422_1149
                || destinationId == R.id.screen_root_422_3003
                || destinationId == R.id.screen_root_422_1186
                || destinationId == R.id.screen_root_422_4101
                || destinationId == R.id.screen_root_422_95
                || destinationId == R.id.screen_root_422_2799
                || destinationId == R.id.screen_root_422_2959
                || destinationId == R.id.screen_root_422_1052
                || destinationId == R.id.screen_root_422_1221
                || destinationId == R.id.screen_root_422_1196
                || destinationId == R.id.screen_root_422_2853
                || destinationId == R.id.screen_root_422_1033) {
            return TAB_EXAM;
        }

        // Tab 3: Nhom / Group
        if (destinationId == R.id.cl_group_rooms_root
                || destinationId == R.id.cl_group_blocks_root
                || destinationId == R.id.cl_group_create_root
                || destinationId == R.id.cl_group_details_root
                || destinationId == R.id.cl_group_join_pass_root
                || destinationId == R.id.cl_group_members_root
                || destinationId == R.id.cl_group_member_box_root
                || destinationId == R.id.cl_group_set_root) {
            return TAB_GROUP;
        }

        return TAB_NONE;
    }

    /**
     * Kiem tra man hinh co phai la man hinh can hien thi Bottom Navigation hay khong.
     */
    public static boolean isBottomNavScreen(@IdRes int destinationId) {
        return MainActivity.shouldShowBottomBar(destinationId);
    }

    public int getCurrentTabIndex() {
        return currentTabIndex;
    }

    public View getIndicator() {
        return indicator;
    }

    public TextView getTabView(int tabIndex) {
        if (tabIndex >= 0 && tabIndex < TAB_COUNT) {
            return tabViews[tabIndex];
        }
        return null;
    }

    /**
     * Giai phong tai nguyen va animation de tranh memory leak khi Activity bi destroy.
     */
    public void destroy() {
        isDestroyed = true;
        if (currentAnimator != null) {
            currentAnimator.cancel();
            currentAnimator = null;
        }
        if (bottomNavView != null && layoutChangeListener != null) {
            bottomNavView.removeOnLayoutChangeListener(layoutChangeListener);
            layoutChangeListener = null;
        }
        if (navController != null && destinationListener != null) {
            navController.removeOnDestinationChangedListener(destinationListener);
            destinationListener = null;
        }
    }
}