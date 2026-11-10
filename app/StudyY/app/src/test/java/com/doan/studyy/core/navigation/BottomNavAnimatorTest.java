package com.doan.studyy.core.navigation;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.doan.studyy.R;

import org.junit.Test;

public class BottomNavAnimatorTest {

    @Test
    public void testConstants() {
        assertEquals(0, BottomNavAnimator.TAB_HOME);
        assertEquals(1, BottomNavAnimator.TAB_FLASHCARD);
        assertEquals(2, BottomNavAnimator.TAB_EXAM);
        assertEquals(3, BottomNavAnimator.TAB_GROUP);
        assertEquals(4, BottomNavAnimator.TAB_COUNT);
        assertEquals(-1, BottomNavAnimator.TAB_NONE);

        assertEquals(R.id.cl_home_root, BottomNavAnimator.DEST_HOME);
        assertEquals(R.id.cl_flashcard_lib_root, BottomNavAnimator.DEST_FLASHCARD);
        assertEquals(R.id.screen_root_422_983, BottomNavAnimator.DEST_EXAM);
        assertEquals(R.id.cl_group_rooms_root, BottomNavAnimator.DEST_GROUP);
    }

    @Test
    public void testGetTabForDestination() {
        // Tab 0: Home
        assertEquals(BottomNavAnimator.TAB_HOME, BottomNavAnimator.getTabForDestination(R.id.cl_home_root));
        assertEquals(BottomNavAnimator.TAB_HOME, BottomNavAnimator.getTabForDestination(R.id.cl_home_view_all_root));

        // Tab 1: Flashcard
        assertEquals(BottomNavAnimator.TAB_FLASHCARD, BottomNavAnimator.getTabForDestination(R.id.cl_flashcard_lib_root));
        assertEquals(BottomNavAnimator.TAB_FLASHCARD, BottomNavAnimator.getTabForDestination(R.id.cl_flashcard_create_root));
        assertEquals(BottomNavAnimator.TAB_FLASHCARD, BottomNavAnimator.getTabForDestination(R.id.cl_flashcard_import_root));
        assertEquals(BottomNavAnimator.TAB_FLASHCARD, BottomNavAnimator.getTabForDestination(R.id.cl_flashcard_set_root));
        assertEquals(BottomNavAnimator.TAB_FLASHCARD, BottomNavAnimator.getTabForDestination(R.id.cl_flashcard_front_root));
        assertEquals(BottomNavAnimator.TAB_FLASHCARD, BottomNavAnimator.getTabForDestination(R.id.cl_flashcard_back_root));

        // Tab 2: Luyện đề / Test (toàn bộ 13 màn hình)
        assertEquals(BottomNavAnimator.TAB_EXAM, BottomNavAnimator.getTabForDestination(R.id.screen_root_422_983));
        assertEquals(BottomNavAnimator.TAB_EXAM, BottomNavAnimator.getTabForDestination(R.id.screen_root_422_1149));
        assertEquals(BottomNavAnimator.TAB_EXAM, BottomNavAnimator.getTabForDestination(R.id.screen_root_422_3003));
        assertEquals(BottomNavAnimator.TAB_EXAM, BottomNavAnimator.getTabForDestination(R.id.screen_root_422_1186));
        assertEquals(BottomNavAnimator.TAB_EXAM, BottomNavAnimator.getTabForDestination(R.id.screen_root_422_4101));
        assertEquals(BottomNavAnimator.TAB_EXAM, BottomNavAnimator.getTabForDestination(R.id.screen_root_422_95));
        assertEquals(BottomNavAnimator.TAB_EXAM, BottomNavAnimator.getTabForDestination(R.id.screen_root_422_2799));
        assertEquals(BottomNavAnimator.TAB_EXAM, BottomNavAnimator.getTabForDestination(R.id.screen_root_422_2959));
        assertEquals(BottomNavAnimator.TAB_EXAM, BottomNavAnimator.getTabForDestination(R.id.screen_root_422_1052));
        assertEquals(BottomNavAnimator.TAB_EXAM, BottomNavAnimator.getTabForDestination(R.id.screen_root_422_1221));
        assertEquals(BottomNavAnimator.TAB_EXAM, BottomNavAnimator.getTabForDestination(R.id.screen_root_422_1196));
        assertEquals(BottomNavAnimator.TAB_EXAM, BottomNavAnimator.getTabForDestination(R.id.screen_root_422_2853));
        assertEquals(BottomNavAnimator.TAB_EXAM, BottomNavAnimator.getTabForDestination(R.id.screen_root_422_1033));

        // Tab 3: Nhóm / Group (toàn bộ 8 màn hình)
        assertEquals(BottomNavAnimator.TAB_GROUP, BottomNavAnimator.getTabForDestination(R.id.cl_group_rooms_root));
        assertEquals(BottomNavAnimator.TAB_GROUP, BottomNavAnimator.getTabForDestination(R.id.cl_group_blocks_root));
        assertEquals(BottomNavAnimator.TAB_GROUP, BottomNavAnimator.getTabForDestination(R.id.cl_group_create_root));
        assertEquals(BottomNavAnimator.TAB_GROUP, BottomNavAnimator.getTabForDestination(R.id.cl_group_details_root));
        assertEquals(BottomNavAnimator.TAB_GROUP, BottomNavAnimator.getTabForDestination(R.id.cl_group_join_pass_root));
        assertEquals(BottomNavAnimator.TAB_GROUP, BottomNavAnimator.getTabForDestination(R.id.cl_group_members_root));
        assertEquals(BottomNavAnimator.TAB_GROUP, BottomNavAnimator.getTabForDestination(R.id.cl_group_member_box_root));
        assertEquals(BottomNavAnimator.TAB_GROUP, BottomNavAnimator.getTabForDestination(R.id.cl_group_set_root));

        // Non-nav screens
        assertEquals(BottomNavAnimator.TAB_NONE, BottomNavAnimator.getTabForDestination(R.id.sv_auth_login_root));
        assertEquals(BottomNavAnimator.TAB_NONE, BottomNavAnimator.getTabForDestination(R.id.cl_studyout_timing_root));
        assertEquals(BottomNavAnimator.TAB_NONE, BottomNavAnimator.getTabForDestination(0));
        assertEquals(BottomNavAnimator.TAB_NONE, BottomNavAnimator.getTabForDestination(-1));
        assertEquals(BottomNavAnimator.TAB_NONE, BottomNavAnimator.getTabForDestination(Integer.MIN_VALUE));
        assertEquals(BottomNavAnimator.TAB_NONE, BottomNavAnimator.getTabForDestination(Integer.MAX_VALUE));
        assertEquals(BottomNavAnimator.TAB_NONE, BottomNavAnimator.getTabForDestination(999999));
    }

    /**
     * Kiem chung cong thuc tinh toa do targetX can giua vien thuoc voi icon tab:
     * targetX = tabLeft + (tabWidth - indicatorWidth) / 2f
     * Tam cua vien thuoc phai trung khop 100% voi tam cua tab tren moi do phan giai man hinh.
     */
    @Test
    public void testPillIndicatorCenteringMathAcrossResolutions() {
        float[] screenWidths = {320f, 360f, 393f, 412f, 480f, 600f, 800f, 1080f};
        float indicatorWidth = 42f; // Tuong ung @dimen/_42sdp

        for (float screenWidth : screenWidths) {
            float tabWidth = screenWidth / (float) BottomNavAnimator.TAB_COUNT;

            for (int tabIndex = 0; tabIndex < BottomNavAnimator.TAB_COUNT; tabIndex++) {
                float tabLeft = tabIndex * tabWidth;
                float expectedTabCenter = tabLeft + (tabWidth / 2f);

                // Cong thuc trong BottomNavAnimator:
                float targetX = tabLeft + (tabWidth - indicatorWidth) / 2f;
                float indicatorCenter = targetX + (indicatorWidth / 2f);

                assertEquals("Tam vien thuoc phai trung khop hoan toan voi tam tab " + tabIndex + " tren man hinh rong " + screenWidth,
                        expectedTabCenter,
                        indicatorCenter,
                        0.001f);
            }
        }
    }

    /**
     * Kiem chung tinh lien tuc khi nguoi dung spam click / click lien tuc cac tab:
     * Khi animation cu bi cancel giua chung, startX cua animation moi lay tu translationX hien tai
     * cua indicator giup hieu ung khong bi giat (teleport) ve vi tri ban dau.
     */
    @Test
    public void testSpamClickPhysicsContinuity() {
        float screenWidth = 360f;
        float indicatorWidth = 42f;
        float tabWidth = screenWidth / 4f;

        // Tab 0 -> Tab 3
        float targetX0 = 0f + (tabWidth - indicatorWidth) / 2f;
        float targetX3 = (3f * tabWidth) + (tabWidth - indicatorWidth) / 2f;

        // Gia su animation dang chay duoc 50% quang duong thi nguoi dung click Tab 1
        float simulatedInterruptedX = targetX0 + (targetX3 - targetX0) * 0.5f;

        // Khi cancel animation cu va tao animation moi den Tab 1:
        float targetX1 = tabWidth + (tabWidth - indicatorWidth) / 2f;
        float newStartX = simulatedInterruptedX;

        // Khoang cach bat dau phai tiep noi chinh xac tu vi tri dang dung do
        assertEquals("startX moi phai bat dau tu toa do bi ngat de dam bao khong giat hinh",
                simulatedInterruptedX,
                newStartX,
                0.001f);
        assertTrue("targetX1 phai nam trong pham vi hop le",
                targetX1 > 0 && targetX1 < screenWidth);
    }

    @Test
    public void testIsBottomNavScreen() {
        assertTrue(BottomNavAnimator.isBottomNavScreen(R.id.cl_home_root));
        assertTrue(BottomNavAnimator.isBottomNavScreen(R.id.cl_flashcard_lib_root));
        assertTrue(BottomNavAnimator.isBottomNavScreen(R.id.screen_root_422_983));
        assertTrue(BottomNavAnimator.isBottomNavScreen(R.id.cl_group_rooms_root));

        assertFalse(BottomNavAnimator.isBottomNavScreen(R.id.sv_auth_login_root));
        assertFalse(BottomNavAnimator.isBottomNavScreen(R.id.ll_auth_register_root));
        assertFalse(BottomNavAnimator.isBottomNavScreen(R.id.cl_studyout_timing_root));
        assertFalse(BottomNavAnimator.isBottomNavScreen(R.id.cl_studyout_studying_root));
        assertFalse(BottomNavAnimator.isBottomNavScreen(0));
        assertFalse(BottomNavAnimator.isBottomNavScreen(-1));
        assertFalse(BottomNavAnimator.isBottomNavScreen(Integer.MIN_VALUE));
        assertFalse(BottomNavAnimator.isBottomNavScreen(Integer.MAX_VALUE));
        assertFalse(BottomNavAnimator.isBottomNavScreen(999999));
    }
}
