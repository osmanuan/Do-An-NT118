package com.doan.studyy.features.auth.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.databinding.S01AuthRegisterFragmentBinding;
import com.doan.studyy.features.auth.viewmodel.RegisterViewModel;

public final class RegisterFragment extends AuthFragment {

    private S01AuthRegisterFragmentBinding binding;
    private RegisterViewModel registerViewModel;
    private boolean isPasswordVisible = false;
    private boolean isConfirmPasswordVisible = false;

    // Khởi tạo giao diện, đăng ký lắng nghe LiveData và sự kiện các nút
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S01AuthRegisterFragmentBinding.bind(view);
        NavController navController = NavHostFragment.findNavController(this);
        registerViewModel = new ViewModelProvider(this).get(RegisterViewModel.class);

        // Nút quay lại và nút chuyển sang Đăng nhập
        binding.btnBack.setOnClickListener(v -> navController.navigateUp());
        binding.btnAuthLogin.setOnClickListener(v -> NavRoutes.navigate(navController, R.id.sv_auth_login_root));

        registerViewModel.getEmailFormatValid().observe(getViewLifecycleOwner(), isValid ->
                binding.etAuthEmail.setError(Boolean.FALSE.equals(isValid) ? "Sai định dạng" : null));

        registerViewModel.getPhoneFormatValid().observe(getViewLifecycleOwner(), isValid ->
                binding.etAuthPhone.setError(Boolean.FALSE.equals(isValid) ? "Sai định dạng" : null));

        // Quan sát kết quả từ API Đăng ký
        registerViewModel.getRegisterState().observe(getViewLifecycleOwner(), resource -> {
            if (resource == null) return;
            binding.btnAuthRegister.setEnabled(!resource.isLoading());
            
            if (resource.isSuccess()) {
                // Đăng ký thành công -> chuyển về màn hình Đăng nhập
                NavRoutes.navigate(navController, R.id.sv_auth_login_root);
            } else if (resource.isError()) {
                // Báo lỗi tổng quát khi API Đăng ký thất bại (ví dụ SĐT đã tồn tại)
                binding.tvAuthTermsError.setText(resource.getErrorMessage());
                binding.tvAuthTermsError.setVisibility(View.VISIBLE);
            }
        });

        binding.btnAuthTermsCheckbox.setOnCheckedChangeListener((btn, isChecked) -> {
            if (isChecked) binding.tvAuthTermsError.setVisibility(View.GONE);
        });

        binding.btnAuthTogglePassword.setOnClickListener(v ->
                togglePassword(binding.etAuthPassword, binding.btnAuthTogglePassword, isPasswordVisible = !isPasswordVisible));
        binding.btnAuthToggleConfirmPassword.setOnClickListener(v ->
                togglePassword(binding.etAuthConfirmPassword, binding.btnAuthToggleConfirmPassword, isConfirmPasswordVisible = !isConfirmPasswordVisible));

        // Theo dõi thay đổi text ô Gmail: gọi hàm checkGmailFormat trong ViewModel
        watchText(binding.etAuthEmail, text -> {
            if (text.trim().isEmpty()) {
                if (binding.etAuthEmail.getError() != null) binding.etAuthEmail.setError(null);
            } else {
                registerViewModel.checkGmailFormat(text.trim());
            }
        });

        // Theo dõi thay đổi text ô Mật khẩu: dùng chung template watchText, xoá lỗi khi đang nhập
        watchText(binding.etAuthPassword, text -> {
            if (binding.etAuthPassword.getError() != null) binding.etAuthPassword.setError(null);
        });

        // Theo dõi thay đổi text ô Xác nhận mật khẩu: dùng chung template watchText, xoá lỗi khi đang nhập
        watchText(binding.etAuthConfirmPassword, text -> {
            if (binding.etAuthConfirmPassword.getError() != null) binding.etAuthConfirmPassword.setError(null);
        });

        // Xoá lỗi cho các ô nhập liệu còn lại khi người dùng gõ
        watchText(binding.etAuthPhone, text -> {
            if (binding.etAuthPhone.getError() != null) binding.etAuthPhone.setError(null);
        });
        watchText(binding.etAuthLastName, text -> {
            if (binding.etAuthLastName.getError() != null) binding.etAuthLastName.setError(null);
        });
        watchText(binding.etAuthFirstName, text -> {
            if (binding.etAuthFirstName.getError() != null) binding.etAuthFirstName.setError(null);
        });

        setupRegisterButton();
    }

    // Kiểm tra các trường nhập liệu và gửi thông tin đăng ký sang ViewModel
    private void setupRegisterButton() {
        binding.btnAuthRegister.setOnClickListener(v -> {
            String lastName = getText(binding.etAuthLastName);
            String firstName = getText(binding.etAuthFirstName);
            String email = getText(binding.etAuthEmail);
            String phone = getText(binding.etAuthPhone);
            String password = getText(binding.etAuthPassword);
            String confirmPassword = getText(binding.etAuthConfirmPassword);

            if (!binding.btnAuthTermsCheckbox.isChecked()) {
                binding.tvAuthTermsError.setVisibility(View.VISIBLE);
                return;
            }
            binding.tvAuthTermsError.setVisibility(View.GONE);

            if (lastName.isEmpty()) { binding.etAuthLastName.setError("Vui lòng nhập họ"); return; }
            if (firstName.isEmpty()) { binding.etAuthFirstName.setError("Vui lòng nhập tên đệm và tên"); return; }
            if (email.isEmpty()) { binding.etAuthEmail.setError("Vui lòng nhập địa chỉ email"); return; }
            if (phone.isEmpty()) { binding.etAuthPhone.setError("Vui lòng nhập số điện thoại"); return; }
            if (password.isEmpty()) { binding.etAuthPassword.setError("Vui lòng nhập mật khẩu"); return; }
            if (password.length() < 8) { binding.etAuthPassword.setError("Mật khẩu phải có ít nhất 8 ký tự"); return; }
            if (!password.equals(confirmPassword)) { binding.etAuthConfirmPassword.setError("Mật khẩu không khớp"); return; }

            registerViewModel.register(lastName, firstName, email, phone, password, confirmPassword, true);
        });
    }

    // Giải phóng binding khi view bị hủy
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}