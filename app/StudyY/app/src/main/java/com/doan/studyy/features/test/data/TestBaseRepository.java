package com.doan.studyy.features.test.data;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.network.ApiCall;
import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.core.network.ApiException;
import com.doan.studyy.data.local.db.StudyYDb;
import com.doan.studyy.data.model.TestAttemptMineRemote;
import com.doan.studyy.data.model.TestDetailRemote;
import com.doan.studyy.data.model.TestPage;
import com.doan.studyy.data.model.TestSummaryRemote;
import com.doan.studyy.features.test.data.model.TestBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/** Nguồn dữ liệu cho màn danh sách đề kiểm tra: kết hợp RoomDB và server API. */
public class TestBaseRepository extends TestRepository {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Za-z0-9]{4,16}$");

    public TestBaseRepository() {
        super();
    }

    public TestBaseRepository(@NonNull Application application) {
        super(application);
    }


    // ==================== DỮ LIỆU CỤC BỘ (ROOMDB) ====================

    public void loadCachedExploreTests(
            @Nullable String query,
            @NonNull Consumer<List<TestBox>> callback
    ) {
        if (testDao == null) {
            MAIN_HANDLER.post(() -> callback.accept(new ArrayList<>()));
            return;
        }
        String normalized = normalizeQuery(query);
        DB_EXECUTOR.execute(() -> {
            List<StudyYDb.ExamInformation> exams = testDao.queryExploreExams(normalized);
            List<TestBox> boxes = new ArrayList<>();
            if (exams != null) {
                for (StudyYDb.ExamInformation exam : exams) {
                    boxes.add(mapExamToTestBox(exam, false));
                }
            }
            if (normalized != null && CODE_PATTERN.matcher(normalized).matches()) {
                for (int i = 0; i < boxes.size(); i++) {
                    String code = boxes.get(i).getCode();
                    if (code != null && code.equalsIgnoreCase(normalized)) {
                        if (i > 0) {
                            TestBox matched = boxes.remove(i);
                            boxes.add(0, matched);
                        }
                        break;
                    }
                }
            }
            MAIN_HANDLER.post(() -> callback.accept(boxes));
        });
    }

    public void loadCachedMyTests(
            @Nullable String query,
            @NonNull Consumer<List<TestBox>> callback
    ) {
        if (testDao == null) {
            MAIN_HANDLER.post(() -> callback.accept(new ArrayList<>()));
            return;
        }
        String normalized = normalizeQuery(query);
        DB_EXECUTOR.execute(() -> {
            List<StudyYDb.ExamInformation> exams = testDao.queryMyExams(normalized);
            List<TestBox> boxes = new ArrayList<>();
            if (exams != null) {
                for (StudyYDb.ExamInformation exam : exams) {
                    boxes.add(mapExamToTestBox(exam, true));
                }
            }
            MAIN_HANDLER.post(() -> callback.accept(boxes));
        });
    }

    public void loadCachedCompletedTests(
            @Nullable String query,
            @NonNull Consumer<List<TestBox>> callback
    ) {
        if (testDao == null) {
            MAIN_HANDLER.post(() -> callback.accept(new ArrayList<>()));
            return;
        }
        String normalized = normalizeQuery(query);
        DB_EXECUTOR.execute(() -> {
            List<StudyYDb.Result> results = testDao.getCompletedResults(normalized);
            // Mỗi đề một dòng (lần nộp mới nhất); danh sách đã sắp mới nhất trước.
            java.util.Map<Long, StudyYDb.Result> latest = new java.util.LinkedHashMap<>();
            java.util.Map<Long, Integer> counts = new java.util.HashMap<>();
            if (results != null) {
                for (StudyYDb.Result result : results) {
                    if (!latest.containsKey(result.eid)) {
                        latest.put(result.eid, result);
                    }
                    counts.merge(result.eid, 1, Integer::sum);
                }
            }
            List<TestBox> boxes = new ArrayList<>();
            for (StudyYDb.Result result : latest.values()) {
                TestBox box = mapResultToTestBox(result);
                int n = counts.get(result.eid);
                box.setDescription(box.getDescription() + " · " + n + " lần thi");
                boxes.add(box);
            }
            MAIN_HANDLER.post(() -> callback.accept(boxes));
        });
    }

    /** Lịch sử các lần nộp của một đề, mới nhất trước. */
    public void loadAttemptHistory(
            long testId,
            @NonNull Consumer<List<StudyYDb.Result>> callback
    ) {
        if (testDao == null) {
            MAIN_HANDLER.post(() -> callback.accept(new ArrayList<>()));
            return;
        }
        DB_EXECUTOR.execute(() -> {
            List<StudyYDb.Result> rows = testDao.getCompletedResultsByExamId(testId);
            List<StudyYDb.Result> out = rows != null ? rows : new ArrayList<>();
            MAIN_HANDLER.post(() -> callback.accept(out));
        });
    }


    // ==================== GỌI SERVER API & ĐỒNG BỘ ROOMDB ====================

    @NonNull
    public ApiCall<TestPage<TestSummaryRemote>> syncExploreTests(
            @Nullable String query,
            int page,
            int size
    ) {
        String normalized = normalizeQuery(query);
        return ApiClient.get().api().publicTests(normalized, page, size)
                .andThen(pageData -> {
                    if (pageData != null) {
                        for (TestSummaryRemote item : pageData.getContent()) {
                            cacheTestSummary(item, false, "EXPLORE");
                        }
                    }
                    if (normalized != null && CODE_PATTERN.matcher(normalized).matches()) {
                        String codeUpper = normalized.toUpperCase(Locale.ROOT);
                        try {
                            TestDetailRemote byCode = ApiClient.get().api()
                                    .publicTestByCode(codeUpper)
                                    .execute();
                            if (byCode != null) {
                                cacheTestDetail(byCode, false, "EXPLORE");
                            }
                        } catch (ApiException | RuntimeException ignored) {
                            // Bỏ qua lỗi 404 khi tìm theo mã để giữ nguyên kết quả tìm theo tiêu đề.
                        }
                    }
                });
    }

    @NonNull
    public ApiCall<TestPage<TestSummaryRemote>> syncMyTests(int page, int size) {
        // Truyền Java null cho status (không truyền chuỗi "null") để bỏ qua query param trên server.
        return ApiClient.get().api().myTests(null, page, size)
                .andThen(pageData -> {
                    if (pageData == null) {
                        return;
                    }
                    for (TestSummaryRemote item : pageData.getContent()) {
                        cacheTestSummary(item, true, "MINE");
                    }
                });
    }

    @NonNull
    public ApiCall<TestPage<TestAttemptMineRemote>> syncCompletedTests(int page, int size) {
        return ApiClient.get().api().myTestAttempts(page, size)
                .andThen(pageData -> {
                    if (pageData == null || testDao == null) {
                        return;
                    }
                    for (TestAttemptMineRemote item : pageData.getContent()) {
                        // Chỉ chèn stub khi chưa có đề trong RoomDB để không ghi đè đề đã tải đầy đủ câu hỏi.
                        if (testDao.getExam(item.getTestId()) == null) {
                            StudyYDb.ExamInformation stub = new StudyYDb.ExamInformation();
                            stub.eid = item.getTestId();
                            stub.givenTitle = item.getTitle();
                            stub.desc = "";
                            stub.questionNum = item.getTotalQuestions();
                            stub.givenTime = 0L;
                            stub.status = TestSummaryRemote.PUBLISHED;
                            stub.isOwner = false;
                            stub.tabType = "";
                            testDao.upsertExam(stub);
                        }

                        StudyYDb.TestRecord record = testDao.getTestRecordByAttemptId(item.getAttemptId());
                        long tid;
                        if (record == null) {
                            StudyYDb.TestRecord stubRecord = new StudyYDb.TestRecord();
                            stubRecord.eid = item.getTestId();
                            stubRecord.attemptId = item.getAttemptId();
                            stubRecord.userChoice = "";
                            stubRecord.flagged = "";
                            stubRecord.Retry = false;
                            stubRecord.Wrong = false;
                            stubRecord.Finish = true;
                            stubRecord.currentIndex = 0;
                            stubRecord.endTime = 0L;
                            tid = upsertTestRecordSafely(stubRecord);
                        } else {
                            tid = record.tid;
                        }

                        StudyYDb.Result existingResult = testDao.getResultByAttemptId(item.getAttemptId());
                        StudyYDb.Result result = existingResult != null ? existingResult : new StudyYDb.Result();
                        result.tid = tid;
                        result.eid = item.getTestId();
                        result.attemptId = item.getAttemptId();
                        result.testTitle = item.getTitle();
                        result.corrects = item.getCorrectCount();
                        result.wrongs = Math.max(0, item.getTotalQuestions() - item.getCorrectCount());
                        result.totalQuestions = item.getTotalQuestions();
                        result.submittedAt = item.getSubmittedAt();
                        upsertResultSafely(result);
                    }
                });
    }

    @Nullable
    private static String normalizeQuery(@Nullable String query) {
        if (query == null) {
            return null;
        }
        String trimmed = query.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    @NonNull
    private static TestBox mapExamToTestBox(@NonNull StudyYDb.ExamInformation exam, boolean myTab) {
        int minutes = durationSecondsToMinutes((int) exam.givenTime);
        StringBuilder desc = new StringBuilder();
        desc.append(exam.questionNum).append(" câu");
        if (minutes > 0) {
            desc.append(" · ").append(minutes).append(" phút");
        }
        if (myTab && TestSummaryRemote.DRAFT.equalsIgnoreCase(exam.status)) {
            desc.append(" · Bản nháp");
        } else if (exam.code != null && !exam.code.trim().isEmpty()) {
            desc.append(" · Mã: ").append(exam.code);
        }
        if (exam.desc != null && !exam.desc.trim().isEmpty()) {
            desc.append(" · ").append(exam.desc.trim());
        }
        return new TestBox(
                exam.eid,
                0L,
                exam.code,
                exam.givenTitle != null ? exam.givenTitle : "",
                desc.toString(),
                exam.status,
                exam.isOwner || myTab,
                exam.questionNum,
                (int) exam.givenTime
        );
    }

    @NonNull
    private TestBox mapResultToTestBox(@NonNull StudyYDb.Result result) {
        int total = result.totalQuestions;
        int percent = total > 0 ? Math.round(result.corrects * 100f / total) : 0;
        String title = result.testTitle;
        if ((title == null || title.trim().isEmpty()) && testDao != null) {
            StudyYDb.ExamInformation exam = testDao.getExam(result.eid);
            if (exam != null && exam.givenTitle != null) {
                title = exam.givenTitle;
            }
        }
        String desc = "Kết quả: " + result.corrects + "/" + total + " câu (" + percent + "%)";
        StudyYDb.ExamInformation exam = testDao != null ? testDao.getExam(result.eid) : null;
        String code = exam != null ? exam.code : null;
        return new TestBox(
                result.eid,
                result.attemptId,
                code,
                title != null && !title.trim().isEmpty() ? title : ("Bài kiểm tra #" + result.eid),
                desc,
                TestSummaryRemote.PUBLISHED,
                false,
                total,
                (int) result.testTime
        );
    }
}
