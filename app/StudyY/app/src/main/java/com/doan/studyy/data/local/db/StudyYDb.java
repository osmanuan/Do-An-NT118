package com.doan.studyy.data.local.db;

import android.content.Context;

import androidx.room.ColumnInfo;
import androidx.room.Dao;
import androidx.room.Database;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Ignore;
import androidx.room.Upsert;
import androidx.room.PrimaryKey;
import androidx.room.Query;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import java.util.List;
import java.util.Objects;

@Database(
        entities = {
                StudyYDb.ExamInformation.class,
                StudyYDb.TestRecord.class,
                StudyYDb.Result.class,
                StudyYDb.FlashcardSetEntity.class,
                StudyYDb.FlashcardItem.class,
                StudyYDb.FlashcardResultEntity.class
        },
        version = 3,
        exportSchema = false
)
public abstract class StudyYDb extends RoomDatabase {

    private static volatile StudyYDb INSTANCE;

    public abstract TestDao testDao();

    public abstract FlashcardDao flashcardDao();

    public static StudyYDb getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (StudyYDb.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    StudyYDb.class,
                                    "studyy_database.db"
                            )
                            .fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
        return INSTANCE;
    }

    // ==================== TEST ENTITIES ====================

    @Entity(tableName = "examInformation")
    public static class ExamInformation {
        @PrimaryKey
        public long eid;
        public String code;
        public String givenTitle;
        public String desc;
        public int questionNum;
        public long givenTime; // durationSeconds
        public String status; // "DRAFT" | "PUBLISHED" | null
        public boolean isOwner;
        public String tabType; // comma-delimited tags: "EXPLORE", "MINE", "LOCAL_DRAFT"
        public String questions; // JSON List<Question>
        public String answers;
        public String questionIds; // JSON List<Long>
        public String optionIds; // JSON List<List<Long>>
        public boolean shuffleQuestions;
        public boolean shuffleAnswers;
        public boolean showResults = true;
    }

    @Entity(
            tableName = "test",
            foreignKeys = {
                    @ForeignKey(
                            entity = ExamInformation.class,
                            parentColumns = "eid",
                            childColumns = "eid",
                            onDelete = ForeignKey.CASCADE
                    )
            }
    )
    public static class TestRecord {
        @PrimaryKey(autoGenerate = true)
        public long tid;
        @ColumnInfo(index = true)
        public long eid;
        public long attemptId;
        public int attemptNo;
        public String expiresAt;
        public String userChoice;
        public String flagged;
        // mark để biết khi nào là người dùng làm lại bài
        public boolean Retry;
        // mark để biết khi nào là người dùng làm lại các câu sai
        public boolean Wrong;
        // mark để biết người dùng đã hoàn thành xong hết bài chưa
        public boolean Finish;
        public int currentIndex;
        // mốc thời gian kết thúc bài làm theo đồng hồ thực (milliseconds từ System.currentTimeMillis())
        public long endTime;
        // JSON List<Question> cho chế độ làm lại các câu sai cục bộ
        public String wrongQuestions;
    }

    @Entity(
            tableName = "Result",
            foreignKeys = {
                    @ForeignKey(
                            entity = TestRecord.class,
                            parentColumns = "tid",
                            childColumns = "tid",
                            onDelete = ForeignKey.CASCADE
                    )
            }
    )
    public static class Result {
        @PrimaryKey(autoGenerate = true)
        public long rid;
        @ColumnInfo(index = true)
        public long tid;
        public long eid;
        public long attemptId;
        public String testTitle;
        public int corrects;
        public int wrongs;
        public int totalQuestions;
        public long testTime;
        public String closedReason;
        public String submittedAt;
    }

    // ==================== FLASHCARD ENTITIES ====================

    @Entity(tableName = "flashcardSet")
    public static class FlashcardSetEntity {
        @PrimaryKey
        public long setId;
        public String name;
        public String description;
        public String visibility;
        public boolean isOwner;
        public int cardCount;

        public FlashcardSetEntity() {
        }

        @Ignore
        public FlashcardSetEntity(
                long setId,
                String name,
                String description,
                String visibility,
                boolean isOwner,
                int cardCount
        ) {
            this.setId = setId;
            this.name = name;
            this.description = description;
            this.visibility = visibility;
            this.isOwner = isOwner;
            this.cardCount = cardCount;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            FlashcardSetEntity that = (FlashcardSetEntity) o;
            return setId == that.setId
                    && isOwner == that.isOwner
                    && cardCount == that.cardCount
                    && Objects.equals(name, that.name)
                    && Objects.equals(description, that.description)
                    && Objects.equals(visibility, that.visibility);
        }

        @Override
        public int hashCode() {
            return Objects.hash(setId, name, description, visibility, isOwner, cardCount);
        }
    }

    @Entity(
            tableName = "flashcard",
            foreignKeys = {
                    @ForeignKey(
                            entity = FlashcardSetEntity.class,
                            parentColumns = "setId",
                            childColumns = "setId",
                            onDelete = ForeignKey.CASCADE
                    )
            }
    )
    public static class FlashcardItem {
        @PrimaryKey
        public long cardId;
        @ColumnInfo(index = true)
        public long setId;
        public String term;
        public String definition;
        // đường dẫn tệp ảnh lưu cục bộ trong thư mục riêng của ứng dụng
        public String frontImage;
        public String backImage;
        // đánh dấu thẻ cần ôn lại sau lượt học
        public boolean isReview;

        public FlashcardItem() {
        }

        @Ignore
        public FlashcardItem(
                long cardId,
                long setId,
                String term,
                String definition,
                String frontImage,
                String backImage,
                boolean isReview
        ) {
            this.cardId = cardId;
            this.setId = setId;
            this.term = term;
            this.definition = definition;
            this.frontImage = frontImage;
            this.backImage = backImage;
            this.isReview = isReview;
        }
    }

    @Entity(
            tableName = "flashcardResult",
            foreignKeys = {
                    @ForeignKey(
                            entity = FlashcardSetEntity.class,
                            parentColumns = "setId",
                            childColumns = "setId",
                            onDelete = ForeignKey.CASCADE
                    )
            }
    )
    public static class FlashcardResultEntity {
        @PrimaryKey(autoGenerate = true)
        public long resultId;
        @ColumnInfo(index = true)
        public long setId;
        public int masteredCount;
        public int reviewCount;
        // >= 0 khi đang học dở dang; -1 khi đã hoàn thành lượt học
        public int currentIndex;
        // thời gian đếm của lượt học (giây)
        public long recordedAt;

        public FlashcardResultEntity() {
        }

        @Ignore
        public FlashcardResultEntity(
                long setId,
                int masteredCount,
                int reviewCount,
                int currentIndex,
                long recordedAt
        ) {
            this.setId = setId;
            this.masteredCount = masteredCount;
            this.reviewCount = reviewCount;
            this.currentIndex = currentIndex;
            this.recordedAt = recordedAt;
        }
    }

    // ==================== TEST DAO ====================

    @Dao
    public interface TestDao {
        @Upsert
        void upsertExam(ExamInformation exam);

        @Upsert
        void upsertExams(List<ExamInformation> exams);

        @Query("SELECT * FROM examInformation WHERE eid = :eid LIMIT 1")
        ExamInformation getExam(long eid);

        @Query("DELETE FROM examInformation WHERE eid = :eid")
        void deleteExamById(long eid);

        @Query("SELECT * FROM examInformation WHERE eid > 0 AND tabType LIKE '%EXPLORE%' "
                + "AND (:q IS NULL OR :q = '' OR givenTitle LIKE '%' || :q || '%' OR code LIKE '%' || :q || '%') "
                + "ORDER BY eid DESC")
        List<ExamInformation> queryExploreExams(String q);

        @Query("SELECT * FROM examInformation WHERE eid > 0 AND (isOwner = 1 OR tabType LIKE '%MINE%') "
                + "AND (:q IS NULL OR :q = '' OR givenTitle LIKE '%' || :q || '%' OR code LIKE '%' || :q || '%') "
                + "ORDER BY eid DESC")
        List<ExamInformation> queryMyExams(String q);

        @Upsert
        long insertTestRecord(TestRecord testRecord);

        @Upsert
        void insertTestRecords(List<TestRecord> testRecords);

        default long upsertTestRecord(TestRecord testRecord) {
            if (testRecord != null && testRecord.attemptId > 0L && testRecord.tid == 0L) {
                TestRecord existing = getTestRecordByAttemptId(testRecord.attemptId);
                if (existing != null) {
                    testRecord.tid = existing.tid;
                }
            }
            return insertTestRecord(testRecord);
        }

        @Query("SELECT * FROM test WHERE eid = :eid ORDER BY tid DESC")
        List<TestRecord> getTestRecordsByExamId(long eid);

        @Query("SELECT * FROM test WHERE attemptId = :attemptId ORDER BY tid DESC LIMIT 1")
        TestRecord getTestRecordByAttemptId(long attemptId);

        @Query("SELECT * FROM test WHERE eid = :eid AND Finish = 0 AND Wrong = 0 ORDER BY tid DESC LIMIT 1")
        TestRecord getActiveTestRecord(long eid);

        @Query("SELECT * FROM test WHERE eid = :eid AND Finish = 1 ORDER BY tid DESC LIMIT 1")
        TestRecord getLatestFinishedTestRecord(long eid);

        @Query("SELECT * FROM test WHERE eid = :eid AND Wrong = 1 AND Finish = 0 ORDER BY tid DESC LIMIT 1")
        TestRecord getWrongRetryTestRecord(long eid);

        @Query("UPDATE test SET userChoice = :userChoice, flagged = :flagged, currentIndex = :currentIndex WHERE tid = :tid")
        void updateTestRecordProgress(long tid, String userChoice, String flagged, int currentIndex);

        @Query("UPDATE test SET userChoice = :userChoice, flagged = :flagged, Finish = 1, Retry = 0 WHERE tid = :tid")
        void markTestRecordFinished(long tid, String userChoice, String flagged);

        @Upsert
        long insertResult(Result result);

        default long upsertResult(Result result) {
            if (result != null && result.attemptId > 0L && result.rid == 0L) {
                Result existing = getResultByAttemptId(result.attemptId);
                if (existing != null) {
                    result.rid = existing.rid;
                }
            }
            return insertResult(result);
        }

        default void upsertResults(List<Result> results) {
            if (results == null) {
                return;
            }
            for (Result item : results) {
                upsertResult(item);
            }
        }

        @Query("SELECT * FROM Result WHERE attemptId = :attemptId ORDER BY rid DESC LIMIT 1")
        Result getResultByAttemptId(long attemptId);

        @Query("SELECT * FROM Result WHERE eid = :eid ORDER BY rid DESC LIMIT 1")
        Result getLatestResultByExamId(long eid);

        @Query("SELECT * FROM Result WHERE attemptId > 0 "
                + "AND (:q IS NULL OR :q = '' OR testTitle LIKE '%' || :q || '%') "
                + "ORDER BY submittedAt DESC, rid DESC")
        List<Result> getCompletedResults(String q);

        @Query("SELECT * FROM Result WHERE attemptId > 0 AND eid = :eid "
                + "ORDER BY submittedAt DESC, rid DESC")
        List<Result> getCompletedResultsByExamId(long eid);

        @Query("DELETE FROM Result WHERE eid = :eid")
        void deleteResultsByExamId(long eid);

        @Query("SELECT COALESCE((SELECT Retry FROM test WHERE eid = :eid ORDER BY tid DESC LIMIT 1), 0)")
        boolean isRetry(long eid);

        @Query("SELECT COALESCE((SELECT Wrong FROM test WHERE eid = :eid ORDER BY tid DESC LIMIT 1), 0)")
        boolean isWrong(long eid);
    }

    // ==================== FLASHCARD DAO ====================

    @Dao
    public interface FlashcardDao {

        // ----- Bộ thẻ (Sets) -----

        @Upsert
        void upsertSet(FlashcardSetEntity set);

        @Upsert
        void upsertSets(List<FlashcardSetEntity> sets);

        @Query("DELETE FROM flashcardSet WHERE setId = :setId")
        void deleteSetById(long setId);

        @Query("SELECT * FROM flashcardSet WHERE setId = :setId LIMIT 1")
        FlashcardSetEntity getSetById(long setId);

        @Query("SELECT * FROM flashcardSet WHERE (:ownerOnly = 0 OR isOwner = 1) "
                + "AND (:q IS NULL OR :q = '' OR name LIKE '%' || :q || '%') "
                + "ORDER BY name COLLATE NOCASE ASC, setId DESC")
        List<FlashcardSetEntity> searchSetsNameAsc(String q, boolean ownerOnly);

        @Query("SELECT * FROM flashcardSet WHERE (:ownerOnly = 0 OR isOwner = 1) "
                + "AND (:q IS NULL OR :q = '' OR name LIKE '%' || :q || '%') "
                + "ORDER BY name COLLATE NOCASE DESC, setId DESC")
        List<FlashcardSetEntity> searchSetsNameDesc(String q, boolean ownerOnly);

        @Query("SELECT * FROM flashcardSet WHERE (:ownerOnly = 0 OR isOwner = 1) "
                + "AND (:q IS NULL OR :q = '' OR name LIKE '%' || :q || '%') "
                + "ORDER BY setId DESC")
        List<FlashcardSetEntity> searchSetsNewest(String q, boolean ownerOnly);

        @Query("SELECT * FROM flashcardSet WHERE (:ownerOnly = 0 OR isOwner = 1) "
                + "AND (:q IS NULL OR :q = '' OR name LIKE '%' || :q || '%') "
                + "ORDER BY setId ASC")
        List<FlashcardSetEntity> searchSetsOldest(String q, boolean ownerOnly);

        default List<FlashcardSetEntity> querySets(String query, boolean ownerOnly, String sort) {
            if ("name_asc".equals(sort)) {
                return searchSetsNameAsc(query, ownerOnly);
            }
            if ("name_desc".equals(sort)) {
                return searchSetsNameDesc(query, ownerOnly);
            }
            if ("oldest".equals(sort)) {
                return searchSetsOldest(query, ownerOnly);
            }
            return searchSetsNewest(query, ownerOnly);
        }

        // ----- Thẻ (Cards) -----

        @Upsert
        void upsertCard(FlashcardItem card);

        @Upsert
        void upsertCards(List<FlashcardItem> cards);

        @Query("DELETE FROM flashcard WHERE cardId = :cardId")
        void deleteCardById(long cardId);

        @Query("DELETE FROM flashcard WHERE setId = :setId")
        void deleteCardsBySetId(long setId);

        @Query("SELECT * FROM flashcard WHERE setId = :setId ORDER BY cardId ASC")
        List<FlashcardItem> getCardsBySetId(long setId);

        @Query("SELECT * FROM flashcard WHERE setId = :setId AND isReview = 1 ORDER BY cardId ASC")
        List<FlashcardItem> getReviewCardsBySetId(long setId);

        @Query("SELECT * FROM flashcard WHERE cardId = :cardId LIMIT 1")
        FlashcardItem getCardById(long cardId);

        @Query("UPDATE flashcard SET frontImage = :path WHERE cardId = :cardId")
        void updateFrontImage(long cardId, String path);

        @Query("UPDATE flashcard SET backImage = :path WHERE cardId = :cardId")
        void updateBackImage(long cardId, String path);

        @Query("UPDATE flashcard SET isReview = :isReview WHERE cardId = :cardId")
        void updateReviewState(long cardId, boolean isReview);

        @Query("UPDATE flashcard SET isReview = 0 WHERE setId = :setId")
        void resetReviewStateBySetId(long setId);

        // ----- Kết quả & Tiến độ học (Results) -----

        @Upsert
        long upsertResult(FlashcardResultEntity result);

        @Query("SELECT * FROM flashcardResult WHERE setId = :setId AND currentIndex >= 0 "
                + "ORDER BY resultId DESC LIMIT 1")
        FlashcardResultEntity getActiveResultBySetId(long setId);

        @Query("DELETE FROM flashcardResult WHERE setId = :setId AND currentIndex >= 0")
        void clearActiveResultBySetId(long setId);

        @Query("SELECT * FROM flashcardResult WHERE setId = :setId AND currentIndex = -1 "
                + "ORDER BY resultId DESC LIMIT 1")
        FlashcardResultEntity getLatestCompletedResultBySetId(long setId);

        @Query("SELECT COUNT(*) FROM flashcardResult WHERE setId = :setId AND currentIndex = -1")
        int getCompletedAttemptCount(long setId);

        @Query("SELECT COALESCE(SUM(recordedAt), 0) FROM flashcardResult "
                + "WHERE setId = :setId AND currentIndex = -1")
        long getTotalCompletedSeconds(long setId);
    }
}
