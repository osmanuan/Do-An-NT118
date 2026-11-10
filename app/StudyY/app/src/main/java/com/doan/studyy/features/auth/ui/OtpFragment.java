package com.doan.studyy.features.auth.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.databinding.S01AuthOtpResetFragmentBinding;
import com.doan.studyy.features.auth.viewmodel.OtpViewModel;
import com.doan.studyy.features.auth.viewmodel.TimerViewModel;

import java.util.Locale;
import java.util.function.Consumer;

public final class OtpFragment extends AuthFragment {

    // Binding để gọi các view (nút bấm, ô nhập) từ file XML giao diện
    private S01AuthOtpResetFragmentBinding binding;
    // ViewModel chứa logic xử lý OTP và đặt lại mật khẩu
    private OtpViewModel otpViewModel;
    // ViewModel quản lý bộ đếm thời gian (để đếm ngược thời gian gửi lại mã)
    private TimerViewModel timerViewModel;
    
    // Cờ lưu trạng thái ẩn/hiện của 2 ô mật khẩu (mặc định là ẩn)
    private boolean isNewPasswordVisible = false;
    private boolean isConfirmPasswordVisible = false;

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S01AuthOtpResetFragmentBinding.bind(view);
        NavController navController = NavHostFragment.findNavController(this);
        
        // Lấy số điện thoại được truyền từ màn Forgot / Register (nếu có)
        String phoneNumber = getArguments() != null
                ? getArguments().getString("phoneNumber", "")
                : "";

        // Khởi tạo các ViewModel
        otpViewModel = new ViewModelProvider(this).get(OtpViewModel.class);
        timerViewModel = new ViewModelProvider(this).get(TimerViewModel.class);

        // Nút back
        binding.btnBack.setOnClickListener(v -> navController.navigateUp());

        // Lắng nghe thời gian đếm ngược từ TimerViewModel
        timerViewModel.getTimeLeft().observe(getViewLifecycleOwner(), seconds -> {
            if (seconds == null) return;
            boolean counting = seconds > 0;
            binding.tvAuthResendTimer.setText(String.format(Locale.getDefault(), "(%02ds)", seconds));
            binding.tvAuthResendTimer.setVisibility(counting ? View.VISIBLE : View.GONE);
            binding.btnAuthResendCode.setEnabled(!counting);
            binding.btnAuthResendCode.setAlpha(counting ? 0.5f : 1.0f);
        });

        // Lắng nghe kết quả đặt lại mật khẩu
        otpViewModel.getResetPasswordState().observe(getViewLifecycleOwner(), resource -> {
            if (resource == null) return;

            binding.btnAuthConfirmReset.setEnabled(!resource.isLoading());

            if (resource.isSuccess()) {
                NavRoutes.navigate(navController, R.id.sv_auth_login_root);
            } else if (resource.isError()) {
                binding.etConfirmPassword.setError(resource.getErrorMessage());
            }
        });

        // Bắt đầu đếm ngược ngay khi mở màn hình (nếu chưa chạy)
        if (Boolean.FALSE.equals(timerViewModel.getIsTimerRunning().getValue())) {
            timerViewModel.startTimer();
        }

        // Xử lý sự kiện click cho các nút bấm
        // Nhấn gửi lại mã -> Bắt đầu đếm ngược lại từ đầu
        binding.btnAuthResendCode.setOnClickListener(v -> timerViewModel.startTimer());

        // Nhấn nút Xác nhận -> Kiểm tra OTP và mật khẩu rồi gửi request đặt lại mật khẩu
        binding.btnAuthConfirmReset.setOnClickListener(v -> {
            String otp = getText(binding.otpPinView);
            String newPass = getText(binding.etNewPassword);
            String confirmPass = getText(binding.etConfirmPassword);

            if (!otpViewModel.isValidOtp(otp)) {
                binding.otpPinView.setError("Vui lòng nhập đủ 6 số OTP");
                return;
            }
            if (newPass.isEmpty()) {
                binding.etNewPassword.setError("Vui lòng nhập mật khẩu mới");
                return;
            }
            if (!otpViewModel.checkPasswordMatch(newPass, confirmPass)) {
                binding.etConfirmPassword.setError("Vui lòng nhập lại mật khẩu");
                return;
            }

            binding.etConfirmPassword.setError(null);
            otpViewModel.resetPassword(phoneNumber, otp, newPass, confirmPass);
        });

        // Xoá lỗi khi người dùng thay đổi dữ liệu nhập
        watchText(binding.otpPinView, text -> {
            if (binding.otpPinView.getError() != null) binding.otpPinView.setError(null);
        });

        watchText(binding.etNewPassword, text -> {
            if (binding.etNewPassword.getError() != null) binding.etNewPassword.setError(null);
        });
        
        watchText(binding.etConfirmPassword, text -> {
            if (binding.etConfirmPassword.getError() != null) binding.etConfirmPassword.setError(null);
        });

        // Xử lý bấm vào icon "Con mắt" để ẩn/hiện mật khẩu bằng hàm kế thừa từ AuthFragment
        binding.btnAuthTogglePassword.setOnClickListener(v -> {
            isNewPasswordVisible = !isNewPasswordVisible;
            togglePassword(binding.etNewPassword, binding.btnAuthTogglePassword, isNewPasswordVisible);
        });
        
        binding.btnAuthToggleConfirmPassword.setOnClickListener(v -> {
            isConfirmPasswordVisible = !isConfirmPasswordVisible;
            togglePassword(binding.etConfirmPassword, binding.btnAuthToggleConfirmPassword, isConfirmPasswordVisible);
        });
    }

    // Xoá tham chiếu giao diện khi màn hình bị đóng để tránh rò rỉ bộ nhớ (Memory Leak)
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}