package com.doan.studyy.features.auth.ui;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.databinding.S01AuthProfileFragmentBinding;
import com.doan.studyy.features.auth.viewmodel.ProfileViewModel;

public final class ProfileFragment extends AuthFragment {

    private S01AuthProfileFragmentBinding binding;
    private ProfileViewModel profileViewModel;
    private boolean isEditing = false;

    private final ActivityResultLauncher<String> avatarPickerLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null && profileViewModel != null) {
                    profileViewModel.uploadAvatar(uri.toString());
                }
            });

    // Bind views, observe ViewModel state directly, and attach UI listeners
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S01AuthProfileFragmentBinding.bind(view);
        NavController navController = NavHostFragment.findNavController(this);
        profileViewModel = new ViewModelProvider(this).get(ProfileViewModel.class);

        profileViewModel.getNameLiveData().observe(getViewLifecycleOwner(), name -> {
            binding.tvAuthUserNameDisplay.setText(name);
            binding.etAuthUsername.setText(name);
        });

        profileViewModel.getInitialsLiveData().observe(getViewLifecycleOwner(), initials ->
                binding.tvAuthAvatarInitials.setText(initials));

        profileViewModel.getEmailLiveData().observe(getViewLifecycleOwner(), email ->
                binding.tvAuthUserEmail.setText(email));

        profileViewModel.getAvatarLiveData().observe(getViewLifecycleOwner(), uri -> {
            if (uri != null && !uri.isEmpty()) {
                binding.ivAvatarImage.setImageURI(Uri.parse(uri));
                binding.ivAvatarImage.setVisibility(View.VISIBLE);
                binding.tvAuthAvatarInitials.setVisibility(View.GONE);
            }
        });

        // Lắng nghe kết quả đăng xuất -> quay về màn hình đăng nhập
        profileViewModel.getLogoutState().observe(getViewLifecycleOwner(), resource -> {
            if (resource == null) return;
            binding.btnAuthLogout.setEnabled(!resource.isLoading());

            if (resource.isSuccess() || resource.isError()) {
                NavOptions options = new NavOptions.Builder()
                        .setPopUpTo(R.id.auth_nav, true)
                        .setEnterAnim(R.anim.slide_in_right)
                        .setExitAnim(R.anim.slide_out_left)
                        .setPopEnterAnim(R.anim.slide_in_left)
                        .setPopExitAnim(R.anim.slide_out_right)
                        .build();
                navController.navigate(R.id.sv_auth_login_root, null, options);
            }
        });

        // Nút Back quay lại màn hình trước
        binding.btnBack.setOnClickListener(v -> navController.navigateUp());

        // Nút Đăng xuất
        binding.btnAuthLogout.setOnClickListener(v -> profileViewModel.logout());

        binding.btnAuthEditAvatar.setOnClickListener(v -> avatarPickerLauncher.launch("image/*"));
        binding.btnAuthEditProfile.setOnClickListener(v -> {
            if (isEditing) finishEditingName();
            else startEditingName();
        });
        
        binding.btnSave.setOnClickListener(v -> {
            if (isEditing) finishEditingName();
        });

        binding.btnAuthClearName.setOnClickListener(v -> binding.etAuthUsername.setText(""));
        binding.etAuthUsername.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                finishEditingName();
                return true;
            }
            return false;
        });

        // Điều hướng các card cài đặt (
        binding.btnAuthPassword.setOnClickListener(v -> {

        });
        binding.btnAuthAccount.setOnClickListener(v -> {

        });

        // Tải thông tin người dùng từ server khi màn hình được tạo
        profileViewModel.loadProfile();
    }

    // Switch profile UI into name and avatar editing mode
    private void startEditingName() {
        isEditing = true;
        binding.btnAuthEditAvatar.setVisibility(View.VISIBLE);
        binding.btnSave.setVisibility(View.VISIBLE);
        binding.llAuthNameInputContainer.setVisibility(View.VISIBLE);
        binding.etAuthUsername.setVisibility(View.VISIBLE);
        binding.btnAuthClearName.setVisibility(View.VISIBLE);
        binding.tvAuthUserNameDisplay.setVisibility(View.GONE);
        binding.btnAuthEditProfile.setVisibility(View.INVISIBLE);
        binding.etAuthUsername.setText(binding.tvAuthUserNameDisplay.getText());
        binding.etAuthUsername.setSelection(binding.etAuthUsername.length());
        binding.etAuthUsername.requestFocus();
    }

    // Save edited name via ViewModel and restore display mode UI
    private void finishEditingName() {
        isEditing = false;
        String newName = getText(binding.etAuthUsername);
        profileViewModel.updateName(newName);
        profileViewModel.saveProfile(newName, profileViewModel.getAvatarLiveData().getValue());
        binding.btnAuthEditAvatar.setVisibility(View.INVISIBLE);
        binding.btnSave.setVisibility(View.INVISIBLE);
        binding.llAuthNameInputContainer.setVisibility(View.GONE);
        binding.etAuthUsername.setVisibility(View.GONE);
        binding.btnAuthClearName.setVisibility(View.GONE);
        binding.tvAuthUserNameDisplay.setVisibility(View.VISIBLE);
        binding.btnAuthEditProfile.setVisibility(View.VISIBLE);
    }

    // Clear view binding reference when view is destroyed
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}