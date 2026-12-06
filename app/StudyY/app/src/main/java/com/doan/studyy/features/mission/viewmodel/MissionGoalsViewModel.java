package com.doan.studyy.features.mission.viewmodel;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.network.ApiException;
import com.doan.studyy.core.network.Resource;
import com.doan.studyy.core.network.body.StudyGoalBody;
import com.doan.studyy.core.network.body.UpdateStudyGoalBody;
import com.doan.studyy.data.model.StudyActivityType;
import com.doan.studyy.data.model.StudyGoal;
import com.doan.studyy.features.mission.data.GoalSchedule;
import com.doan.studyy.features.mission.data.MissionGoalsRepository;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Trạng thái ngăn kéo "Mục tiêu": mục tiêu của ngày đang xem + thêm (nhiều ngày) / sửa / xóa. */
public class MissionGoalsViewModel extends MissionViewModel {

    private static final ExecutorService BATCH = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "studyy-goal-batch");
        t.setDaemon(true);
        return t;
    });
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private final MissionGoalsRepository repository = new MissionGoalsRepository();

    private final MutableLiveData<LocalDate> date = new MutableLiveData<>(LocalDate.now());
    private final MutableLiveData<Resource<List<StudyGoal>>> goals = new MutableLiveData<>();
    private final MutableLiveData<Resource<GoalSchedule.BatchResult>> createState =
            new MutableLiveData<>();
    private final MutableLiveData<Resource<StudyGoal>> updateState = new MutableLiveData<>();
    private final MutableLiveData<Resource<Void>> deleteState = new MutableLiveData<>();

    public MissionGoalsViewModel() {
        super();
    }

    @NonNull
    private static String zone() {
        return ZoneId.systemDefault().getId();
    }

    @NonNull
    public LiveData<LocalDate> getDate() {
        return date;
    }

    @NonNull
    public LocalDate currentDate() {
        LocalDate d = date.getValue();
        return d == null ? LocalDate.now() : d;
    }

    @NonNull
    public LiveData<Resource<List<StudyGoal>>> getGoals() {
        return goals;
    }

    @NonNull
    public LiveData<Resource<GoalSchedule.BatchResult>> getCreateState() {
        return createState;
    }

    @NonNull
    public LiveData<Resource<StudyGoal>> getUpdateState() {
        return updateState;
    }

    @NonNull
    public LiveData<Resource<Void>> getDeleteState() {
        return deleteState;
    }

    /** Đổi ngày đang xem rồi tải lại. */
    public void setDate(@NonNull LocalDate day) {
        date.setValue(day);
        load();
    }

    /** Tải mục tiêu hiệu lực của ngày đang xem kèm tiến độ. */
    public void load() {
        execute(repository.goalsOf(currentDate().toString(), zone()), goals);
    }

    /**
     * Tạo lần lượt từng mục tiêu theo lịch. Mục đã tồn tại (409) được bỏ qua, lỗi khác dừng lại
     * và báo số mục đã tạo được.
     */
    public void create(
            @NonNull StudyActivityType type,
            long targetSeconds,
            int targetCount,
            @NonNull List<GoalSchedule.Slot> slots
    ) {
        createState.setValue(Resource.loading());
        BATCH.execute(() -> {
            int created = 0;
            int skipped = 0;
            String error = null;
            for (GoalSchedule.Slot slot : slots) {
                StudyGoalBody body = slot.isWeekly()
                        ? StudyGoalBody.weekly(
                                slot.getWeekday(), type, targetSeconds, targetCount, false)
                        : StudyGoalBody.daily(
                                slot.getDate().toString(), type, targetSeconds, targetCount, false);
                try {
                    repository.create(body, zone()).execute();
                    created++;
                } catch (ApiException e) {
                    if (e.getKind() == ApiException.Kind.CONFLICT) {
                        skipped++;
                    } else {
                        error = e.getUserMessage();
                        break;
                    }
                } catch (RuntimeException e) {
                    error = "Đã xảy ra lỗi không mong đợi. Vui lòng thử lại.";
                    break;
                }
            }
            GoalSchedule.BatchResult result = new GoalSchedule.BatchResult(created, skipped, error);
            MAIN.post(() -> createState.setValue(Resource.success(result)));
        });
    }

    public void update(@NonNull StudyGoal goal, long targetSeconds, int targetCount) {
        execute(
                repository.update(
                        goal.getId(),
                        new UpdateStudyGoalBody(targetSeconds, targetCount, goal.isRepeatInDay()),
                        zone()),
                updateState
        );
    }

    public void delete(long id) {
        execute(repository.delete(id), deleteState);
    }

    /** Xóa kết quả đã xử lý để không bị phát lại; tách riêng để các thao tác không đè nhau. */
    public void consumeCreate() {
        createState.setValue(null);
    }

    public void consumeUpdate() {
        updateState.setValue(null);
    }

    public void consumeDelete() {
        deleteState.setValue(null);
    }
}
