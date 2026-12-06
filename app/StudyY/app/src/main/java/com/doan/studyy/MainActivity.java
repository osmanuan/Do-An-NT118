package com.doan.studyy;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.NavGraph;
import androidx.navigation.NavInflater;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.core.navigation.ScreenNavigator;
import com.doan.studyy.core.navigation.ScreenRegistry;
import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.data.local.pref.SessionManager;
import com.doan.studyy.features.auth.ui.LoginFragment;
import com.doan.studyy.features.flashcard.ui.FlashcardBaseFragment;
import com.doan.studyy.features.group.data.GroupState;
import com.doan.studyy.features.notifications.tracking.NotificationRouter;
import com.doan.studyy.features.room.data.MeetingClient;
import com.doan.studyy.features.room.ui.MeetingPip;
import com.doan.studyy.features.splash.SplashScreenController;
import com.doan.studyy.features.test.data.model.TestNavArgs;

import java.util.LinkedHashMap;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private static ScreenRegistry registry;
    private static ScreenNavigator navigator;

    private SplashScreenController splashScreenController;
    @Nullable
    private NavController mainNavController;
    private Runnable meetingStateListener;

    @SuppressLint("ResourceType")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        // Include and initialize the splash screen controller
        splashScreenController = new SplashScreenController(this);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            if (splashScreenController != null) {
                splashScreenController.onApplyWindowInsets(systemBars);
            }
            return insets;
        });

        // Setup and start splash screen animation
        splashScreenController.setup(savedInstanceState);

        //load the screen registry first so we can take
        //all of the information about the whole screens which is called spec
        //defined in com.doan.studyy/core/navigation/ScreenRegistry
        ScreenRegistry registry = ScreenRegistry.load(this);

        //create a navhostfragment to host the fragments
        NavHostFragment host = (NavHostFragment) getSupportFragmentManager().findFragmentById(R.id.nav_host);

        //we would create a navcontroller on this class directly
        if(host != null) {
            NavController mainNav = host.getNavController();
            mainNavController = mainNav;

            // Gan thanh dieu huong duoi TRUOC khi dat graph: listener duoc goi
            // ngay khi graph duoc dat, nho vay trang thai hien/an dung ngay tu
            // man hinh dau tien chu khong phai cho den lan chuyen man hinh sau.
            ScreenNavigator.bind(this, mainNav);

            // Dat graph MOI lan Activity duoc tao, ke ca khi dang khoi phuc.
            //
            // Truoc day khoi lenh nay nam trong `if (savedInstanceState == null)`.
            // Nhung NavHostFragment trong activity_main.xml khong khai bao
            // app:navGraph, nen khi Activity bi tao lai (nguoi dung tat/mo man
            // hinh, he thong thu hoi tien trinh, doi cau hinh...) graph **khong
            // duoc dat o dau ca**, va fragment dau tien goi getGraph() se nem:
            //
            //   IllegalStateException: You must call setGraph() before
            //   calling getGraph()
            //
            // Tren may that vivo, loi nay lam app chet ngay khi bat man hinh
            // lai trong luc dang hoc ngoai app.
            //
            // Goi setGraph() khi dang khoi phuc la dung y dinh cua Navigation:
            // NavController da restoreState() san, va setGraph() se ap lai
            // back stack cu len graph moi. Start destination khong con y nghia
            // trong truong hop nay (back stack da co san).
            NavInflater inflater = mainNav.getNavInflater();
            NavGraph graph = inflater.inflate(R.navigation.main_nav);

            // Doc phien that tu SessionManager thay vi hardcode false.
            //
            // Truoc day app luon vao man dang nhap ke ca khi da dang nhap:
            // nguoi dung dang nhap xong, tat app, mo lai thi bi bat dang
            // nhap lai. Token nam trong SharedPreferences nen chi can doc ra
            // la biet.
            boolean loggedIn = SessionManager.get().isLoggedIn();

            graph.setStartDestination(loggedIn ? R.id.home_nav : R.id.auth_nav);
            mainNav.setGraph(graph);

            // Dải quay lại cuộc gọi: cập nhật khi đổi màn hình hoặc cuộc gọi bắt đầu/kết thúc.
            meetingStateListener = this::updateMeetingBanner;
            MeetingClient.addStateListener(meetingStateListener);
            mainNav.addOnDestinationChangedListener((c, d, a) -> updateMeetingBanner());
            findViewById(R.id.tv_meeting_banner).setOnClickListener(v -> {
                if (!MeetingClient.isActive() || GroupState.current() == null
                        || !SessionManager.get().isLoggedIn()) {
                    return;
                }
                // Đã có phòng họp trong back stack (vd. phòng → chat) thì quay về nó, không
                // chồng một phòng thứ hai lên.
                if (!mainNav.popBackStack(R.id.cl_meeting_room_root, false)) {
                    NavRoutes.navigate(mainNav, R.id.cl_meeting_room_root);
                }
            });

            if (loggedIn) {
                handleNotificationDeepLink(getIntent());
            }

            // Phien het han o bat ky man nao: ve man dang nhap va bo sach back
            // stack, de Back khong quay lai giao dien da dang nhap.
            ApiClient.setSessionExpiredListener(() -> runOnUiThread(() -> {
                NavDestination current = mainNav.getCurrentDestination();
                if (isDestroyed() || current == null
                        || current.getId() == R.id.sv_auth_login_root) {
                    return;
                }
                Bundle args = new Bundle();
                args.putInt(LoginFragment.ARG_MESSAGE_RES, R.string.msg_auth_session_expired);
                NavRoutes.navigate(mainNav, R.id.sv_auth_login_root, NavRoutes.clearAll(), args);
            }));
        }
        else {
            android.util.Log.d("NAV_TEST", "NavHostFragment not found");
            throw new IllegalStateException(
                    "NavHostFragment not found"
            );
        }
    }

    /** Hiện/ẩn dải "Đang trong cuộc gọi" khi người dùng ở màn khác trong lúc cuộc gọi còn chạy. */
    private void updateMeetingBanner() {
        android.view.View banner = findViewById(R.id.tv_meeting_banner);
        NavHostFragment host = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host);
        if (banner == null || host == null) {
            return;
        }
        NavDestination current = host.getNavController().getCurrentDestination();
        boolean inRoom = current != null && (current.getId() == R.id.cl_meeting_room_root
                || current.getId() == R.id.cl_meeting_devices_root);
        boolean show = MeetingClient.isActive() && !inRoom && !isInPictureInPictureMode();
        banner.setVisibility(show ? android.view.View.VISIBLE : android.view.View.GONE);
    }

    @Override
    protected void onUserLeaveHint() {
        super.onUserLeaveHint();
        // Thoát app (Home/Recents) khi đang ở phòng họp: thu nhỏ thành cửa sổ nổi.
        if (MeetingPip.canEnter()
                && getPackageManager().hasSystemFeature(
                        android.content.pm.PackageManager.FEATURE_PICTURE_IN_PICTURE)) {
            try {
                enterPictureInPictureMode(new android.app.PictureInPictureParams.Builder()
                        .setAspectRatio(new android.util.Rational(9, 16))
                        .build());
            } catch (IllegalStateException | IllegalArgumentException ignored) {
                // Máy/cấu hình không cho PiP: giữ nguyên hành vi thường.
            }
        }
    }

    @Override
    public void onPictureInPictureModeChanged(boolean isInPictureInPictureMode,
                                              android.content.res.Configuration newConfig) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig);
        MeetingPip.setInPip(isInPictureInPictureMode);
        View nav = findViewById(R.id.bottom_navigation);
        if (nav != null && isInPictureInPictureMode) {
            nav.setVisibility(View.GONE);
        }
        MeetingClient.notifyState();
        updateMeetingBanner();
    }

    @Override
    protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (mainNavController != null && SessionManager.get().isLoggedIn()) {
            handleNotificationDeepLink(intent);
        }
    }

    private void handleNotificationDeepLink(@Nullable Intent intent) {
        if (intent == null || mainNavController == null) {
            return;
        }
        Map<String, String> normalized = extractIntentExtras(intent);
        if (normalized == null || normalized.isEmpty()) {
            return;
        }
        NotificationRouter.RouteSpec spec = NotificationRouter.resolve(null, null, normalized);
        if (spec == null) {
            return;
        }

        boolean navigated = routeFromNotificationSpec(spec);
        clearConsumedNotificationExtras(intent);
        if (navigated && splashScreenController != null) {
            splashScreenController.dismiss(true);
        }
    }

    private boolean routeFromNotificationSpec(@NonNull NotificationRouter.RouteSpec spec) {
        if (mainNavController == null) {
            return false;
        }
        int destId = spec.destinationId;
        if (destId == R.id.cl_home_root
                || destId == R.id.cl_flashcard_base_root
                || destId == R.id.cl_test_explore_root) {
            return NavRoutes.navigateToTab(mainNavController, destId);
        }
        if (destId == R.id.cl_flashcard_card_base_root) {
            Bundle args = new Bundle();
            args.putLong(FlashcardBaseFragment.ARG_SET_ID, spec.flashcardSetId);
            NavOptions options = isCurrentDestination(R.id.cl_flashcard_card_base_root)
                    ? new NavOptions.Builder().setPopUpTo(R.id.cl_flashcard_card_base_root, true).build()
                    : null;
            return NavRoutes.navigate(mainNavController, destId, options, args);
        }
        if (destId == R.id.cl_test_taking_root) {
            Bundle args = new Bundle();
            args.putLong(TestNavArgs.ARG_TEST_ID, spec.testId);
            args.putLong(TestNavArgs.ARG_ATTEMPT_ID, spec.attemptId);
            NavOptions options = isCurrentDestination(R.id.cl_test_taking_root)
                    ? new NavOptions.Builder().setPopUpTo(R.id.cl_test_taking_root, true).build()
                    : null;
            return NavRoutes.navigate(mainNavController, destId, options, args);
        }
        if (destId == R.id.cl_home_view_all_root) {
            NavOptions options = isCurrentDestination(R.id.cl_home_view_all_root)
                    ? new NavOptions.Builder().setLaunchSingleTop(true).build()
                    : null;
            return NavRoutes.navigate(mainNavController, destId, options, null);
        }
        return NavRoutes.navigate(mainNavController, destId);
    }

    private boolean isCurrentDestination(@IdRes int destinationId) {
        if (mainNavController == null) {
            return false;
        }
        NavDestination current = mainNavController.getCurrentDestination();
        return current != null && current.getId() == destinationId;
    }

    @Nullable
    private Map<String, String> extractIntentExtras(@NonNull Intent intent) {
        Bundle extras = intent.getExtras();
        if (extras == null || extras.isEmpty()) {
            return null;
        }
        Map<String, Object> raw = new LinkedHashMap<>();
        for (String key : extras.keySet()) {
            if (key == null) {
                continue;
            }
            @SuppressWarnings("deprecation")
            Object value = extras.get(key);
            if (value != null) {
                raw.put(key, value);
            }
        }
        return NotificationRouter.normalizeRawExtras(raw);
    }

    private void clearConsumedNotificationExtras(@NonNull Intent intent) {
        for (String key : NotificationRouter.CONSUMED_INTENT_KEYS) {
            intent.removeExtra(key);
        }
    }

    @Override
    protected void onDestroy() {
        if (meetingStateListener != null) {
            MeetingClient.removeStateListener(meetingStateListener);
        }
        ApiClient.setSessionExpiredListener(null);
        if (splashScreenController != null) {
            splashScreenController.destroy();
        }
        super.onDestroy();
    }
}
