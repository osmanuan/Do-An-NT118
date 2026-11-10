package com.doan.studyy.features.auth.ui;

import android.graphics.Typeface;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.ImageView;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;

import java.util.function.Consumer;

public abstract class AuthFragment extends BaseScreenFragment {

    // Template hàm tiện ích TextWatcher dùng chung cho toàn bộ các màn Auth (Register, Login, OTP...)
    // Tối giản TextWatcher mặc định, chỉ lắng nghe sự kiện sau khi người dùng nhập (afterTextChanged)
    protected void watchText(EditText et, Consumer<String> onAfterChanged) {
        if (et == null || onAfterChanged == null) return;
        et.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                onAfterChanged.accept(s != null ? s.toString() : "");
            }
        });
    }

    // Hàm tiện ích: Đổi trạng thái hiển thị (chữ thường/chấm tròn) và đổi hình icon con mắt
    // Được sử dụng chung cho tất cả các Fragment liên quan đến xác thực (Login, Register, OTP...)
    protected void togglePassword(EditText et, ImageView btn, boolean isVisible) {
        Typeface tf = et.getTypeface();
        // Đổi hình icon con mắt (mở hoặc đóng)
        btn.setImageResource(isVisible ? R.drawable.ic_eye_toggle_open : R.drawable.ic_eye_toggle_closed);
        // Đổi InputType để hiện chữ thường hoặc chuyển thành dấu chấm bảo mật
        et.setInputType(InputType.TYPE_CLASS_TEXT | (isVisible
                ? InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                : InputType.TYPE_TEXT_VARIATION_PASSWORD));
        et.setTypeface(tf);
        // Đưa con trỏ chuột (cursor) về cuối đoạn text
        if (et.getText() != null) et.setSelection(et.getText().length());
    }

    // Hàm tiện ích: Lấy chuỗi văn bản đã cắt khoảng trắng 2 đầu từ EditText
    // Dùng chung cho tất cả các Fragment khi cần lấy dữ liệu nhập
    protected String getText(EditText et) {
        return (et != null && et.getText() != null) ? et.getText().toString().trim() : "";
    }

    @Override
    public void onViewCreated(@androidx.annotation.NonNull android.view.View view, @androidx.annotation.Nullable android.os.Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
    }
}
