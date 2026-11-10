package com.doan.studyy.features.auth.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.databinding.S01AuthLoginFragmentBinding;
import com.doan.studyy.features.auth.viewmodel.LoginViewModel;

public final class LoginFragment extends AuthFragment {

    private S01AuthLoginFragmentBinding binding;
    private LoginViewModel loginViewModel;
    private boolean isPasswordVisible = false;

    // Khởi tạo giao diện, lắng nghe LiveData và thiết lập các sự kiện click
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        NavController navController = NavHostFragment.findNavController(this);
        binding = S01AuthLoginFragmentBinding.bind(view);
        loginViewModel = new ViewModelProvider(this).get(LoginViewModel.class);

        // Đăng ký Observer một lần duy nhất tại đây để nhận lỗi định dạng
        loginViewModel.getUsernameFormatValid().observe(getViewLifecycleOwner(), isValid -> {
            if (isValid != null) {
                binding.etAuthEmailPhone.setError(!isValid ? "Sai định dạng" : null);
            }
        });

        // Lắng nghe lỗi để trống mật khẩu
        loginViewModel.getPasswordEmptyError().observe(getViewLifecycleOwner(), isEmpty -> {
            if (isEmpty != null) {
                binding.etAuthPassword.setError(isEmpty ? "Vui lòng nhập mật khẩu" : null);
            }
        });

        // Lắng nghe kết quả kiểm tra tài khoản & mật khẩu từ DB (qua Repository)
        loginViewModel.getLoginState().observe(getViewLifecycleOwner(), resource -> {
            if (resource == null) return;

            binding.btnAuthLogin.setEnabled(!resource.isLoading());

            if (true) {
                // Dang nhap xong quay lai khong duoc thay man hinh dang nhap,
                // nhung home_nav la nested graph nen phai qua NavRoutes.
                NavOptions options = new NavOptions.Builder()
                        .setPopUpTo(R.id.auth_nav, true)
                        .setEnterAnim(R.anim.slide_in_right)
                        .setExitAnim(R.anim.slide_out_left)
                        .setPopEnterAnim(R.anim.slide_in_left)
                        .setPopExitAnim(R.anim.slide_out_right)
                        .build();
                NavRoutes.navigate(navController, R.id.cl_home_root, options);
            } else if (resource.isError()) {
                binding.etAuthPassword.setError(resource.getErrorMessage());
            }
        });

        // Đổi trạng thái ẩn/hiện mật khẩu khi nhấn icon con mắt bằng hàm tiện ích từ AuthFragment
        binding.btnAuthTogglePassword.setOnClickListener(v -> {
            isPasswordVisible = !isPasswordVisible;
            togglePassword(binding.etAuthPassword, binding.btnAuthTogglePassword, isPasswordVisible);
        });

        // Gửi thông tin username và password sang ViewModel khi nhấn nút đăng nhập
        binding.btnAuthLogin.setOnClickListener(v -> {
            String username = getText(binding.etAuthEmailPhone);
            String password = getText(binding.etAuthPassword);
            loginViewModel.login(username, password);
        });
    }

    // Giải phóng view binding khi view bị hủy
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}