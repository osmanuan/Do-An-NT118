package com.doan.studyy;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.annotation.IdRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.navigation.NavController;
import androidx.navigation.NavGraph;
import androidx.navigation.NavInflater;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.core.navigation.BottomNavAnimator;
import com.doan.studyy.core.navigation.ScreenNavigator;
import com.doan.studyy.core.navigation.ScreenRegistry;
import com.doan.studyy.features.splash.SplashScreenController;

public class MainActivity extends AppCompatActivity {

    private static ScreenRegistry registry;
    private static ScreenNavigator navigator;

    private SplashScreenController splashScreenController;
    private BottomNavAnimator bottomNavAnimator;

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

            if(savedInstanceState == null) {
                NavInflater inflater = mainNav.getNavInflater();
                NavGraph graph = inflater.inflate(R.navigation.main_nav);
                //Boolean loggedIn = checkLoginStatus();
                boolean loggedIn = true;
                if (loggedIn) {
                    android.util.Log.d("NAV_TEST", "User logged in. Navigating to HOME");
                    graph.setStartDestination(R.id.home_nav);
                } else {
                    android.util.Log.d("NAV_TEST", "User not logged in. Navigating to AUTH");
                    graph.setStartDestination(R.id.auth_nav);
                }
                mainNav.setGraph(graph);
            }
            
            View bottomNav = findViewById(R.id.bottom_navigation);
            if (bottomNav != null) {
                bottomNavAnimator = new BottomNavAnimator(bottomNav, mainNav);
            }

            mainNav.addOnDestinationChangedListener((controller, destination, arguments) -> {
                int id = destination.getId();
                if (shouldShowBottomBar(id)) {
                    if (bottomNav != null) {
                        bottomNav.setVisibility(View.VISIBLE);
                    }
                    if (bottomNavAnimator != null) {
                        bottomNavAnimator.animateToTab(id);
                    }
                } else {
                    if (bottomNav != null) {
                        bottomNav.setVisibility(View.GONE);
                    }
                }
            });
        }
        else {
            android.util.Log.d("NAV_TEST", "NavHostFragment not found");
            throw new IllegalStateException(
                    "NavHostFragment not found"
            );
        }
    }

    /**
     * Kiem tra xem man hinh co can hien thi thanh bottom navigation bar hay khong.
     * Cac man hinh hien thi gom 4 tab chinh:
     * - Home tab (Trang chu): R.id.cl_home_root
     * - Flashcard tab: R.id.cl_flashcard_lib_root
     * - Test / Luyen de tab: R.id.screen_root_422_983, R.id.screen_root_422_2959, R.id.screen_root_422_3003
     * - Group / Nhom tab: R.id.cl_group_rooms_root, R.id.cl_group_blocks_root
     *
     * Cac man hinh KHONG hien thi: Auth (Login, Register, Forgot, Otp, Terms, Privacy...),
     * Study ngoai app (Timing, Studying, Pause, Summary, Wait), Splash screen.
     *
     * @param destinationId ID destination trong Navigation Graph
     * @return true neu man hinh can hien thi navibar, false neu khong
     */
    public static boolean shouldShowBottomBar(@IdRes int destinationId) {
        return destinationId == R.id.cl_home_root
                || destinationId == R.id.cl_flashcard_lib_root
                || destinationId == R.id.screen_root_422_983
                || destinationId == R.id.screen_root_422_2959
                || destinationId == R.id.screen_root_422_3003
                || destinationId == R.id.cl_group_rooms_root
                || destinationId == R.id.cl_group_blocks_root;
    }

    /**
     * Helper method instance cho caller su dung.
     */
    public boolean isBottomNavScreen(@IdRes int destinationId) {
        return shouldShowBottomBar(destinationId);
    }

    public BottomNavAnimator getBottomNavAnimator() {
        return bottomNavAnimator;
    }

    @Override
    protected void onDestroy() {
        if (bottomNavAnimator != null) {
            bottomNavAnimator.destroy();
        }
        if (splashScreenController != null) {
            splashScreenController.destroy();
        }
        super.onDestroy();
    }
}
