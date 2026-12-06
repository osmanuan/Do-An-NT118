package com.doan.studyy.features.test;

import android.app.Application;
import android.content.Context;
import android.database.sqlite.SQLiteConstraintException;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.arch.core.executor.ArchTaskExecutor;
import androidx.arch.core.executor.TaskExecutor;
import androidx.room.DatabaseConfiguration;
import androidx.room.InvalidationTracker;
import androidx.sqlite.db.SupportSQLiteOpenHelper;

import com.doan.studyy.data.local.db.StudyYDb;
import com.doan.studyy.features.test.data.TestRepository;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Shared JVM test doubles for {@link StudyYDb}, {@link StudyYDb.TestDao} (enforcing Room
 * foreign-key invariants in memory), and synchronous {@link ArchTaskExecutor} execution.
 */
public final class TestDbTestSupport {

    private TestDbTestSupport() {
    }

    public static void installSyncArchExecutor() {
        ArchTaskExecutor.getInstance().setDelegate(new TaskExecutor() {
            @Override
            public void executeOnDiskIO(@NonNull Runnable runnable) {
                runnable.run();
            }

            @Override
            public void postToMainThread(@NonNull Runnable runnable) {
                runnable.run();
            }

            @Override
            public boolean isMainThread() {
                return true;
            }
        });
    }

    public static void clearSyncArchExecutor() {
        ArchTaskExecutor.getInstance().setDelegate(null);
    }

    @NonNull
    public static Application createStubApplication() {
        return new Application() {
            @Override
            public Context getApplicationContext() {
                return this;
            }
        };
    }

    public static void installStubDb(@NonNull StudyYDb.TestDao testDao) throws Exception {
        StudyYDb stubDb = new StudyYDb() {
            @Override
            public TestDao testDao() {
                return testDao;
            }

            @Override
            public FlashcardDao flashcardDao() {
                return null;
            }

            @NonNull
            @Override
            protected SupportSQLiteOpenHelper createOpenHelper(@NonNull DatabaseConfiguration config) {
                throw new UnsupportedOperationException("Not used in JVM unit test");
            }

            @NonNull
            @Override
            protected InvalidationTracker createInvalidationTracker() {
                return new InvalidationTracker(this, Collections.emptyMap(), Collections.emptyMap());
            }

            @Override
            public void clearAllTables() {
            }
        };
        Field instanceField = StudyYDb.class.getDeclaredField("INSTANCE");
        instanceField.setAccessible(true);
        instanceField.set(null, stubDb);
    }

    public static void clearStubDb() throws Exception {
        Field instanceField = StudyYDb.class.getDeclaredField("INSTANCE");
        instanceField.setAccessible(true);
        instanceField.set(null, null);
    }

    public static void injectTestDao(@NonNull TestRepository repository, @NonNull StudyYDb.TestDao dao)
            throws Exception {
        Field daoField = TestRepository.class.getDeclaredField("testDao");
        daoField.setAccessible(true);
        daoField.set(repository, dao);
    }

    public static void awaitDbExecutor() throws Exception {
        Field execField = TestRepository.class.getDeclaredField("DB_EXECUTOR");
        execField.setAccessible(true);
        java.util.concurrent.ExecutorService executor =
                (java.util.concurrent.ExecutorService) execField.get(null);
        CountDownLatch latch = new CountDownLatch(1);
        executor.execute(latch::countDown);
        if (!latch.await(5, TimeUnit.SECONDS)) {
            throw new AssertionError("Timed out waiting for TestRepository.DB_EXECUTOR");
        }
    }

    /**
     * In-memory {@link StudyYDb.TestDao} enforcing {@link StudyYDb.ExamInformation} ->
     * {@link StudyYDb.TestRecord} -> {@link StudyYDb.Result} foreign keys just like SQLite.
     */
    public static final class FkEnforcingTestDao implements StudyYDb.TestDao {

        public final Map<Long, StudyYDb.ExamInformation> exams = Collections.synchronizedMap(new LinkedHashMap<>());
        public final Map<Long, StudyYDb.TestRecord> records = Collections.synchronizedMap(new LinkedHashMap<>());
        public final Map<Long, StudyYDb.Result> results = Collections.synchronizedMap(new LinkedHashMap<>());

        private long nextTid = 1L;
        private long nextRid = 1L;
        @Nullable
        public volatile CountDownLatch onGetExamGate;
        @Nullable
        public volatile CountDownLatch onGetExamEntered;

        @Override
        public synchronized void upsertExam(StudyYDb.ExamInformation exam) {
            exams.put(exam.eid, exam);
        }

        @Override
        public synchronized void upsertExams(List<StudyYDb.ExamInformation> list) {
            if (list != null) {
                for (StudyYDb.ExamInformation e : list) {
                    upsertExam(e);
                }
            }
        }

        @Override
        public StudyYDb.ExamInformation getExam(long eid) {
            CountDownLatch entered = onGetExamEntered;
            if (entered != null) {
                entered.countDown();
            }
            CountDownLatch gate = onGetExamGate;
            if (gate != null) {
                try {
                    gate.await(5, TimeUnit.SECONDS);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
            }
            synchronized (this) {
                return exams.get(eid);
            }
        }

        @Override
        public synchronized void deleteExamById(long eid) {
            exams.remove(eid);
        }

        @Override
        public synchronized List<StudyYDb.ExamInformation> queryExploreExams(String q) {
            return new ArrayList<>(exams.values());
        }

        @Override
        public synchronized List<StudyYDb.ExamInformation> queryMyExams(String q) {
            return new ArrayList<>(exams.values());
        }

        @Override
        public synchronized long insertTestRecord(StudyYDb.TestRecord testRecord) {
            if (!exams.containsKey(testRecord.eid)) {
                throw new SQLiteConstraintException(
                        "FOREIGN KEY constraint failed (missing ExamInformation eid=" + testRecord.eid + ")");
            }
            if (testRecord.tid <= 0L) {
                testRecord.tid = nextTid++;
            } else if (testRecord.tid >= nextTid) {
                nextTid = testRecord.tid + 1L;
            }
            records.put(testRecord.tid, testRecord);
            return testRecord.tid;
        }

        @Override
        public synchronized void insertTestRecords(List<StudyYDb.TestRecord> testRecords) {
            if (testRecords != null) {
                for (StudyYDb.TestRecord r : testRecords) {
                    insertTestRecord(r);
                }
            }
        }

        @Override
        public synchronized List<StudyYDb.TestRecord> getTestRecordsByExamId(long eid) {
            List<StudyYDb.TestRecord> out = new ArrayList<>();
            for (StudyYDb.TestRecord r : records.values()) {
                if (r.eid == eid) {
                    out.add(r);
                }
            }
            return out;
        }

        @Override
        public synchronized StudyYDb.TestRecord getTestRecordByAttemptId(long attemptId) {
            StudyYDb.TestRecord match = null;
            for (StudyYDb.TestRecord r : records.values()) {
                if (r.attemptId == attemptId) {
                    match = r;
                }
            }
            return match;
        }

        @Override
        public synchronized StudyYDb.TestRecord getActiveTestRecord(long eid) {
            StudyYDb.TestRecord match = null;
            for (StudyYDb.TestRecord r : records.values()) {
                if (r.eid == eid && !r.Finish && !r.Wrong) {
                    match = r;
                }
            }
            return match;
        }

        @Override
        public synchronized StudyYDb.TestRecord getLatestFinishedTestRecord(long eid) {
            StudyYDb.TestRecord match = null;
            for (StudyYDb.TestRecord r : records.values()) {
                if (r.eid == eid && r.Finish) {
                    match = r;
                }
            }
            return match;
        }

        @Override
        public synchronized StudyYDb.TestRecord getWrongRetryTestRecord(long eid) {
            StudyYDb.TestRecord match = null;
            for (StudyYDb.TestRecord r : records.values()) {
                if (r.eid == eid && r.Wrong && !r.Finish) {
                    match = r;
                }
            }
            return match;
        }

        @Override
        public synchronized void updateTestRecordProgress(long tid, String userChoice, String flagged, int currentIndex) {
            StudyYDb.TestRecord r = records.get(tid);
            if (r != null) {
                r.userChoice = userChoice;
                r.flagged = flagged;
                r.currentIndex = currentIndex;
            }
        }

        @Override
        public synchronized void markTestRecordFinished(long tid, String userChoice, String flagged) {
            StudyYDb.TestRecord r = records.get(tid);
            if (r != null) {
                r.userChoice = userChoice;
                r.flagged = flagged;
                r.Finish = true;
                r.Retry = false;
            }
        }

        @Override
        public synchronized long insertResult(StudyYDb.Result result) {
            if (!records.containsKey(result.tid)) {
                throw new SQLiteConstraintException(
                        "FOREIGN KEY constraint failed (missing TestRecord tid=" + result.tid + ")");
            }
            if (result.rid <= 0L) {
                result.rid = nextRid++;
            } else if (result.rid >= nextRid) {
                nextRid = result.rid + 1L;
            }
            results.put(result.rid, result);
            return result.rid;
        }

        @Override
        public synchronized StudyYDb.Result getResultByAttemptId(long attemptId) {
            StudyYDb.Result match = null;
            for (StudyYDb.Result r : results.values()) {
                if (r.attemptId == attemptId) {
                    match = r;
                }
            }
            return match;
        }

        @Override
        public synchronized StudyYDb.Result getLatestResultByExamId(long eid) {
            StudyYDb.Result match = null;
            for (StudyYDb.Result r : results.values()) {
                if (r.eid == eid) {
                    match = r;
                }
            }
            return match;
        }

        @Override
        public synchronized List<StudyYDb.Result> getCompletedResults(String q) {
            return new ArrayList<>(results.values());
        }

        @Override
        public synchronized List<StudyYDb.Result> getCompletedResultsByExamId(long eid) {
            List<StudyYDb.Result> out = new ArrayList<>();
            for (StudyYDb.Result r : results.values()) {
                if (r.eid == eid && r.attemptId > 0L) {
                    out.add(r);
                }
            }
            return out;
        }

        @Override
        public synchronized void deleteResultsByExamId(long eid) {
            results.values().removeIf(r -> r.eid == eid);
        }

        @Override
        public synchronized boolean isRetry(long eid) {
            List<StudyYDb.TestRecord> list = getTestRecordsByExamId(eid);
            return !list.isEmpty() && list.get(list.size() - 1).Retry;
        }

        @Override
        public synchronized boolean isWrong(long eid) {
            List<StudyYDb.TestRecord> list = getTestRecordsByExamId(eid);
            return !list.isEmpty() && list.get(list.size() - 1).Wrong;
        }
    }
}
