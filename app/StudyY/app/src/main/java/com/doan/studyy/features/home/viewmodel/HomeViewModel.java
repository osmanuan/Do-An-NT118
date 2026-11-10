package com.doan.studyy.features.home.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.base.BaseViewModel;
import com.doan.studyy.core.network.Resource;
import com.doan.studyy.data.model.User;
import com.doan.studyy.features.home.data.HomeRepository;

import java.util.Locale;

// ViewModel managing data for the home screen
public class HomeViewModel extends BaseViewModel {

    private final HomeRepository repository = new HomeRepository();

    //cần lấy dữ liệu thống kê về thời gian học hn, tgian học mục tiêu, tgian học trung bình
    private long currentStudySeconds = 47916; // 13 giờ 18 phút 36 giây

    private final MutableLiveData<String> todayTimer = new MutableLiveData<>(formatTime(currentStudySeconds));
    private final MutableLiveData<String> todayGoal = new MutableLiveData<>("Mục tiêu: 2 giờ / ngày");
    private final MutableLiveData<String> averageTimer = new MutableLiveData<>("01 giờ 48 phút");
    private final MutableLiveData<String> subtitle = new MutableLiveData<>("");
    private final MutableLiveData<String> avatar = new MutableLiveData<>("");
    private final MutableLiveData<String> avatarUrl = new MutableLiveData<>("");

    public HomeViewModel() {
        super();
        fetchUser();
    }

    public void fetchUser() {
        execute(repository.getMe(), new MutableLiveData<Resource<User>>() {
            @Override
            public void setValue(Resource<User> value) {
                super.setValue(value);
                if (value != null && value.isSuccess() && value.getData() != null) {
                    User user = value.getData();
                    subtitle.setValue("Chào buổi sáng, " + user.getFirstName() + "!");
                    avatar.setValue(user.getInitials());
                    if (user.getAvatarUrl() != null && !user.getAvatarUrl().isEmpty()) {
                        avatarUrl.setValue(user.getAvatarUrl());
                    }
                }
            }
        });
    }

    // Returns today study timer LiveData
    public LiveData<String> getTodayTimer() {
        return todayTimer;
    }

    // Returns today goal LiveData
    public LiveData<String> getTodayGoal() {
        return todayGoal;
    }

    // Returns average study timer LiveData
    public LiveData<String> getAverageTimer() {
        return averageTimer;
    }

    // Returns greeting subtitle LiveData
    public LiveData<String> getSubtitle() {
        return subtitle;
    }

    // Returns user avatar initials LiveData
    public LiveData<String> getAvatar() {
        return avatar;
    }

    // Returns user avatar URL LiveData
    public LiveData<String> getAvatarUrl() {
        return avatarUrl;
    }

    // Chuyển đổi tổng số giây thành định dạng HH:mm:ss
    private String formatTime(long totalSeconds) {
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        return String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds);
    }
}
