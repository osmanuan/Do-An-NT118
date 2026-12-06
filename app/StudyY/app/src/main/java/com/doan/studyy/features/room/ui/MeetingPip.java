package com.doan.studyy.features.room.ui;

import com.doan.studyy.features.room.data.MeetingClient;

/**
 * Trạng thái dùng chung giữa phòng họp và Activity để quyết định có vào cửa sổ nổi (PiP)
 * khi người dùng thoát app hay không, và để phòng họp ẩn giao diện thừa khi đang ở PiP.
 */
public final class MeetingPip {

    private static boolean roomVisible;
    private static boolean suppressed;
    private static boolean inPip;

    private MeetingPip() {
    }

    /** Màn phòng họp đang hiển thị. */
    public static void setRoomVisible(boolean visible) {
        roomVisible = visible;
    }

    /**
     * Tạm tắt PiP khi app tự mở một màn hệ thống (xin quyền, chọn chia sẻ màn hình): các màn
     * đó cũng làm Activity nhận onUserLeaveHint nhưng người dùng chưa rời app.
     */
    public static void setSuppressed(boolean value) {
        suppressed = value;
    }

    public static boolean canEnter() {
        return roomVisible && !suppressed && MeetingClient.isActive();
    }

    public static void setInPip(boolean value) {
        inPip = value;
    }

    public static boolean isInPip() {
        return inPip;
    }
}
