package com.doan.studyy;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.doan.studyy.core.navigation.BottomNavAnimator;

import org.junit.Test;

/**
 * Unit test kiem tra danh sach cac man hinh hien thi Bottom Navigation Bar.
 */
public class BottomNavigationScreensTest {

    @Test
    public void mainTabsShouldShowBottomBar() {
        // Tab 1: Home (Trang chu)
        assertTrue("cl_home_root phai hien thi bottom nav",
                MainActivity.shouldShowBottomBar(R.id.cl_home_root));

        // Tab 2: Flashcard (Thu vien flashcard)
        assertTrue("cl_flashcard_lib_root phai hien thi bottom nav",
                MainActivity.shouldShowBottomBar(R.id.cl_flashcard_lib_root));

        // Tab 3: Test / Luyen de (Kham pha de, De cua toi, Da lam)
        assertTrue("screen_root_422_983 phai hien thi bottom nav",
                MainActivity.shouldShowBottomBar(R.id.screen_root_422_983));
        assertTrue("screen_root_422_2959 phai hien thi bottom nav",
                MainActivity.shouldShowBottomBar(R.id.screen_root_422_2959));
        assertTrue("screen_root_422_3003 phai hien thi bottom nav",
                MainActivity.shouldShowBottomBar(R.id.screen_root_422_3003));

        // Tab 4: Group / Nhom (Danh sach phong hoc, Danh sach chan)
        assertTrue("cl_group_rooms_root phai hien thi bottom nav",
                MainActivity.shouldShowBottomBar(R.id.cl_group_rooms_root));
        assertTrue("cl_group_blocks_root phai hien thi bottom nav",
                MainActivity.shouldShowBottomBar(R.id.cl_group_blocks_root));
    }

    @Test
    public void nonBottomNavScreensShouldNotShowBottomBar() {
        // Auth screens khong duoc hien thi
        assertFalse("sv_auth_login_root khong duoc hien thi bottom nav",
                MainActivity.shouldShowBottomBar(R.id.sv_auth_login_root));
        assertFalse("ll_auth_register_root khong duoc hien thi bottom nav",
                MainActivity.shouldShowBottomBar(R.id.ll_auth_register_root));
        assertFalse("sv_auth_forgot_pass_root khong duoc hien thi bottom nav",
                MainActivity.shouldShowBottomBar(R.id.sv_auth_forgot_pass_root));
        assertFalse("sv_auth_otp_reset_root khong duoc hien thi bottom nav",
                MainActivity.shouldShowBottomBar(R.id.sv_auth_otp_reset_root));
        assertFalse("sv_auth_profile_root khong duoc hien thi bottom nav",
                MainActivity.shouldShowBottomBar(R.id.sv_auth_profile_root));
        assertFalse("cl_auth_terms_root khong duoc hien thi bottom nav",
                MainActivity.shouldShowBottomBar(R.id.cl_auth_terms_root));
        assertFalse("cl_auth_privacy_root khong duoc hien thi bottom nav",
                MainActivity.shouldShowBottomBar(R.id.cl_auth_privacy_root));

        // Study outside screens khong duoc hien thi
        assertFalse("cl_studyout_timing_root khong duoc hien thi bottom nav",
                MainActivity.shouldShowBottomBar(R.id.cl_studyout_timing_root));
        assertFalse("cl_studyout_root khong duoc hien thi bottom nav",
                MainActivity.shouldShowBottomBar(R.id.cl_studyout_root));
        assertFalse("cl_studyout_studying_root khong duoc hien thi bottom nav",
                MainActivity.shouldShowBottomBar(R.id.cl_studyout_studying_root));
        assertFalse("cl_studyout_pause_root khong duoc hien thi bottom nav",
                MainActivity.shouldShowBottomBar(R.id.cl_studyout_pause_root));
        assertFalse("cl_studyout_summary_root khong duoc hien thi bottom nav",
                MainActivity.shouldShowBottomBar(R.id.cl_studyout_summary_root));

        // Home sub-screen khong duoc hien thi bottom nav
        assertFalse("cl_home_view_all_root khong duoc hien thi bottom nav",
                MainActivity.shouldShowBottomBar(R.id.cl_home_view_all_root));

        // Statistics screens khong duoc hien thi bottom nav
        assertFalse("cl_statistics_total_time_root khong duoc hien thi bottom nav",
                MainActivity.shouldShowBottomBar(R.id.cl_statistics_total_time_root));
        assertFalse("cl_statistics_distribution_root khong duoc hien thi bottom nav",
                MainActivity.shouldShowBottomBar(R.id.cl_statistics_distribution_root));
        assertFalse("cl_statistics_average_root khong duoc hien thi bottom nav",
                MainActivity.shouldShowBottomBar(R.id.cl_statistics_average_root));
        assertFalse("cl_statistics_flashcard_root khong duoc hien thi bottom nav",
                MainActivity.shouldShowBottomBar(R.id.cl_statistics_flashcard_root));
        assertFalse("cl_statistics_test_root khong duoc hien thi bottom nav",
                MainActivity.shouldShowBottomBar(R.id.cl_statistics_test_root));
        assertFalse("cl_statistics_ranking_root khong duoc hien thi bottom nav",
                MainActivity.shouldShowBottomBar(R.id.cl_statistics_ranking_root));

        // Sub-flows chi tiet khong duoc hien thi
        assertFalse("cl_flashcard_create_root khong duoc hien thi bottom nav",
                MainActivity.shouldShowBottomBar(R.id.cl_flashcard_create_root));
        assertFalse("screen_root_422_1033 (test taking) khong duoc hien thi bottom nav",
                MainActivity.shouldShowBottomBar(R.id.screen_root_422_1033));
        assertFalse("cl_group_create_root khong duoc hien thi bottom nav",
                MainActivity.shouldShowBottomBar(R.id.cl_group_create_root));

        // Invalid IDs
        assertFalse(MainActivity.shouldShowBottomBar(0));
        assertFalse(MainActivity.shouldShowBottomBar(-1));
    }

    @Test
    public void consistencyWithBottomNavAnimator() {
        int[] testIds = {
                R.id.cl_home_root,
                R.id.cl_flashcard_lib_root,
                R.id.screen_root_422_983,
                R.id.screen_root_422_2959,
                R.id.screen_root_422_3003,
                R.id.cl_group_rooms_root,
                R.id.cl_group_blocks_root,
                R.id.sv_auth_login_root,
                R.id.cl_studyout_timing_root,
                R.id.cl_flashcard_create_root,
                R.id.screen_root_422_1033,
                0,
                -1
        };

        for (int id : testIds) {
            assertEquals("Ket qua kiem tra giua MainActivity va BottomNavAnimator phai dong nhat cho id " + id,
                    MainActivity.shouldShowBottomBar(id),
                    BottomNavAnimator.isBottomNavScreen(id));
        }
    }
}
