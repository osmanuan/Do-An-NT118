package com.doan.studyy.core.utils;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.annotation.SuppressLint;
import android.view.MotionEvent;
import android.view.View;

/**
 * Tiện ích animation tương tác (touch feedback, press bounce, fade...)
 * Tạo cảm giác phản hồi mượt mà, trực quan khi người dùng chạm vào các nút hoặc thẻ trên màn hình.
 */
public final class ViewAnimationUtils {

    private ViewAnimationUtils() {
    }

    /**
     * Gắn hiệu ứng thu nhỏ nhẹ (scale down khi bấm, bounce back khi thả) cho View.
     * Thích hợp cho các nút bấm, card, item có click listener.
     */
    @SuppressLint("ClickableViewAccessibility")
    public static void applyTouchScaleEffect(View view) {
        if (view == null) return;

        view.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    v.animate()
                            .scaleX(0.96f)
                            .scaleY(0.96f)
                            .setDuration(100)
                            .start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.animate()
                            .scaleX(1.0f)
                            .scaleY(1.0f)
                            .setDuration(120)
                            .start();
                    break;
            }
            return false; // Cho phep OnClickListener hoat dong binh thuong
        });
    }

    /**
     * Animation fade-in xuất hiện nhẹ cho 1 view hoặc container.
     */
    public static void fadeIn(View view, long duration) {
        if (view == null) return;
        view.setAlpha(0f);
        view.setVisibility(View.VISIBLE);
        view.animate()
                .alpha(1f)
                .setDuration(duration > 0 ? duration : 200)
                .setListener(null)
                .start();
    }

    /**
     * Animation fade-out biến mất cho 1 view.
     */
    public static void fadeOut(View view, long duration, int endVisibility) {
        if (view == null) return;
        view.animate()
                .alpha(0f)
                .setDuration(duration > 0 ? duration : 200)
                .setListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        view.setVisibility(endVisibility);
                    }
                })
                .start();
    }
}
