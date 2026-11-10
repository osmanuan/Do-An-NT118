package com.doan.studyy.features.auth.viewmodel;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.network.Resource;
import com.doan.studyy.data.model.User;
import com.doan.studyy.features.auth.data.ProfileRepository;

public class ProfileViewModel extends AuthViewModel {

    private final ProfileRepository profileRepository = new ProfileRepository();

    private final MutableLiveData<String> nameLiveData = new MutableLiveData<>("");
    private final MutableLiveData<String> emailLiveData = new MutableLiveData<>("");
    private final MutableLiveData<String> avatarLiveData = new MutableLiveData<>("");
    private final MutableLiveData<String> initialsLiveData = new MutableLiveData<>(calculateInitials(""));
    private final MutableLiveData<Boolean> nameChangedLiveData = new MutableLiveData<>(false);

    // LiveData trạng thái gọi API từ Repository
    private final MutableLiveData<Resource<User>> profileState = new MutableLiveData<>();
    private final MutableLiveData<Resource<User>> updateProfileState = new MutableLiveData<>();
    private final MutableLiveData<Resource<Void>> logoutState = new MutableLiveData<>();
    private final MutableLiveData<Resource<Void>> changePasswordState = new MutableLiveData<>();

    public LiveData<String> getNameLiveData() { return nameLiveData; }
    public LiveData<String> getEmailLiveData() { return emailLiveData; }
    public LiveData<String> getAvatarLiveData() { return avatarLiveData; }
    public LiveData<String> getInitialsLiveData() { return initialsLiveData; }
    public LiveData<Boolean> getNameChangedLiveData() { return nameChangedLiveData; }

    public LiveData<Resource<User>> getProfileState() { return profileState; }
    public LiveData<Resource<User>> getUpdateProfileState() { return updateProfileState; }
    public LiveData<Resource<Void>> getLogoutState() { return logoutState; }
    public LiveData<Resource<Void>> getChangePasswordState() { return changePasswordState; }

    // Gọi API lấy thông tin người dùng đang đăng nhập từ DB
    public void loadProfile() {
        execute(profileRepository.getProfile().andThen(user -> {
            if (user != null) {
                String displayName = user.getDisplayName();
                String contact = (user.getEmail() != null && !user.getEmail().isEmpty())
                        ? user.getEmail()
                        : (user.getPhoneNumber() != null ? user.getPhoneNumber() : "");

                nameLiveData.postValue(displayName);
                initialsLiveData.postValue(user.getInitials());
                emailLiveData.postValue(contact);
                if (user.getAvatarUrl() != null && !user.getAvatarUrl().isEmpty()) {
                    avatarLiveData.postValue(user.getAvatarUrl());
                }
            }
        }), profileState);
    }

    // Đăng xuất tài khoản
    public void logout() {
        execute(profileRepository.logout(), logoutState);
    }

    // Đổi mật khẩu khi đang đăng nhập
    public void changePassword(String newPassword, String confirmPassword, @Nullable String currentPassword) {
        execute(profileRepository.changePassword(newPassword, confirmPassword, currentPassword), changePasswordState);
    }

    // Update avatar URI state when user selects a new image
    public void uploadAvatar(String avatarUriString) {
        if (avatarUriString != null && !avatarUriString.isEmpty()) {
            avatarLiveData.setValue(avatarUriString);
        }
    }

    // Compare new name with current name and update name and initials if changed
    public void updateName(String newName) {
        String trimmed = newName != null ? newName.trim() : "";
        boolean changed = !trimmed.isEmpty() && !trimmed.equals(nameLiveData.getValue());
        if (changed) {
            nameLiveData.setValue(trimmed);
            initialsLiveData.setValue(calculateInitials(trimmed));
        }
        nameChangedLiveData.setValue(changed);
    }

    // Gọi API cập nhật thông tin
    public void saveProfile(String fullName, String avatarUrl) {
        String lastName = "";
        String firstName = "";
        
        if (fullName != null && !fullName.trim().isEmpty()) {
            String[] parts = fullName.trim().split("\\s+");
            if (parts.length == 1) {
                firstName = parts[0];
            } else {
                lastName = parts[0];
                StringBuilder fnBuilder = new StringBuilder();
                for (int i = 1; i < parts.length; i++) {
                    fnBuilder.append(parts[i]);
                    if (i < parts.length - 1) fnBuilder.append(" ");
                }
                firstName = fnBuilder.toString();
            }
        }
        
        execute(profileRepository.updateProfile(firstName, lastName, avatarUrl).andThen(user -> {
            if (user != null) {
                String displayName = user.getDisplayName();
                nameLiveData.postValue(displayName);
                initialsLiveData.postValue(user.getInitials());
                if (user.getAvatarUrl() != null && !user.getAvatarUrl().isEmpty()) {
                    avatarLiveData.postValue(user.getAvatarUrl());
                }
            }
        }), updateProfileState);
    }

    // Compute 2-character uppercase initials from full name
    private static String calculateInitials(String name) {
        if (name == null || name.trim().isEmpty()) return "";
        String[] parts = name.trim().split("\\s+");
        return (parts.length == 1
                ? parts[0].substring(0, Math.min(2, parts[0].length()))
                : "" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase();
    }
}
