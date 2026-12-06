package com.doan.studyy.features.home.data;

import androidx.annotation.NonNull;

import com.doan.studyy.core.base.BaseRepository;
import com.doan.studyy.core.network.ApiCall;
import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.data.model.StudyGoal;
import com.doan.studyy.data.model.StudyStatistics;
import com.doan.studyy.data.model.User;
import com.doan.studyy.data.repository.AuthRepository;

import java.util.List;

public class HomeRepository extends BaseRepository {

    public HomeRepository() {
        super();
    }

    /** {@code GET /auth/me} — hồ sơ người đang đăng nhập. */
    @NonNull
    public ApiCall<User> getMe() {
        return AuthRepository.get().me();
    }

    /**
     * {@code GET /study-sessions/statistics} — thời gian học thật.
     *
     * <p>Cùng endpoint với màn "Tổng thời gian học", nên đồng hồ ở Trang chủ và
     * số trong màn thống kê không bao giờ lệch nhau.
     */
    @NonNull
    public ApiCall<StudyStatistics> statistics() {
        return ApiClient.get().api().studyStatistics();
    }

    /** {@code GET /study-goals} — mục tiêu hiệu lực của {@code date} (yyyy-MM-dd) kèm tiến độ. */
    @NonNull
    public ApiCall<List<StudyGoal>> goalsOf(@NonNull String date, @NonNull String zone) {
        return ApiClient.get().api().studyGoals(date, zone);
    }
}
