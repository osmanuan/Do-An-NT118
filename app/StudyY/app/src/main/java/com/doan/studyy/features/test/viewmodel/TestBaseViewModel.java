package com.doan.studyy.features.test.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.network.Resource;
import com.doan.studyy.data.model.TestAttemptMineRemote;
import com.doan.studyy.data.model.TestPage;
import com.doan.studyy.data.model.TestSummaryRemote;
import com.doan.studyy.features.test.data.TestBaseRepository;
import com.doan.studyy.features.test.data.model.TestBox;

import java.util.List;

/** ViewModel cho màn danh sách đề kiểm tra (Khám phá / Bài của tôi / Đã làm). */
public class TestBaseViewModel extends TestViewModel {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    private static final int PAGE_SIZE = 20;

    private final TestBaseRepository repository;

    // danh sách các bài kiểm tra theo từng tab
    private final MutableLiveData<List<TestBox>> exploreTests = new MutableLiveData<>();
    private final MutableLiveData<List<TestBox>> myTests = new MutableLiveData<>();
    private final MutableLiveData<List<TestBox>> completedTests = new MutableLiveData<>();

    private final MutableLiveData<Resource<TestPage<TestSummaryRemote>>> exploreSyncState = new MutableLiveData<>();
    private final MutableLiveData<Resource<TestPage<TestSummaryRemote>>> mySyncState = new MutableLiveData<>();
    private final MutableLiveData<Resource<TestPage<TestAttemptMineRemote>>> completedSyncState = new MutableLiveData<>();

    private String query;
    private int activeTab = 0;
    private int exploreRequestSeq = 0;
    private int myTestsRequestSeq = 0;
    private int completedRequestSeq = 0;

    public TestBaseViewModel(@NonNull Application application) {
        super(application);
        repository = new TestBaseRepository(application);
    }


    // ==================== QUẢN LÝ DANH SÁCH BÀI KIỂM TRA ====================

    public LiveData<List<TestBox>> getExploreTests() {
        return exploreTests;
    }

    public LiveData<List<TestBox>> getMyTests() {
        return myTests;
    }

    public LiveData<List<TestBox>> getCompletedTests() {
        return completedTests;
    }

    public void setExploreTests(List<TestBox> list) {
        exploreTests.setValue(list);
    }

    public void setMyTests(List<TestBox> list) {
        myTests.setValue(list);
    }

    public void setCompletedTests(List<TestBox> list) {
        completedTests.setValue(list);
    }

    public void setQuery(@Nullable String query) {
        this.query = query;
    }

    @Nullable
    public String getQuery() {
        return query;
    }

    public void setActiveTab(int activeTab) {
        this.activeTab = activeTab;
    }

    public int getActiveTab() {
        return activeTab;
    }


    // ==================== LẤY DỮ LIỆU (ROOMDB & SERVER) ====================

    public void loadActiveTab() {
        if (activeTab == 1) {
            loadMyTests(query);
        } else if (activeTab == 2) {
            loadCompletedTests(query);
        } else {
            loadExploreTests(query);
        }
    }

    public void loadExploreTests() {
        loadExploreTests(query);
    }

    public void loadExploreTests(@Nullable String searchQuery) {
        final String currentQuery = searchQuery;
        final int seq = ++exploreRequestSeq;
        repository.loadCachedExploreTests(currentQuery, items -> {
            if (seq == exploreRequestSeq) {
                exploreTests.setValue(items);
            }
        });
        execute(
                repository.syncExploreTests(currentQuery, 0, PAGE_SIZE)
                        .andThen(ignored -> repository.loadCachedExploreTests(
                                currentQuery,
                                items -> {
                                    if (seq == exploreRequestSeq) {
                                        exploreTests.postValue(items);
                                    }
                                }
                        )),
                exploreSyncState
        );
    }

    public void loadMyTests() {
        loadMyTests(query);
    }

    public void loadMyTests(@Nullable String searchQuery) {
        final String currentQuery = searchQuery;
        final int seq = ++myTestsRequestSeq;
        repository.loadCachedMyTests(currentQuery, items -> {
            if (seq == myTestsRequestSeq) {
                myTests.setValue(items);
            }
        });
        execute(
                repository.syncMyTests(0, PAGE_SIZE)
                        .andThen(ignored -> repository.loadCachedMyTests(
                                currentQuery,
                                items -> {
                                    if (seq == myTestsRequestSeq) {
                                        myTests.postValue(items);
                                    }
                                }
                        )),
                mySyncState
        );
    }

    public void loadAttemptHistory(
            long testId,
            @NonNull java.util.function.Consumer<List<com.doan.studyy.data.local.db.StudyYDb.Result>> callback
    ) {
        repository.loadAttemptHistory(testId, callback);
    }

    public void loadCompletedTests() {
        loadCompletedTests(query);
    }

    public void loadCompletedTests(@Nullable String searchQuery) {
        final String currentQuery = searchQuery;
        final int seq = ++completedRequestSeq;
        repository.loadCachedCompletedTests(currentQuery, items -> {
            if (seq == completedRequestSeq) {
                completedTests.setValue(items);
            }
        });
        execute(
                repository.syncCompletedTests(0, PAGE_SIZE)
                        .andThen(ignored -> repository.loadCachedCompletedTests(
                                currentQuery,
                                items -> {
                                    if (seq == completedRequestSeq) {
                                        completedTests.postValue(items);
                                    }
                                }
                        )),
                completedSyncState
        );
    }
}
