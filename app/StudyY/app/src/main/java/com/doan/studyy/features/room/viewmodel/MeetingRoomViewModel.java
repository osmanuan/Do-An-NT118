package com.doan.studyy.features.room.viewmodel;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.core.network.Resource;
import com.doan.studyy.data.model.MeetingGrant;

/** Xin quyen vao phong goi (token LiveKit) tu server. */
public class MeetingRoomViewModel extends RoomViewModel {

    private final MutableLiveData<Resource<MeetingGrant>> grant = new MutableLiveData<>();

    public MeetingRoomViewModel() {
        super();
    }

    @NonNull
    public LiveData<Resource<MeetingGrant>> getGrant() {
        return grant;
    }

    public void requestGrant(@NonNull String room, @Nullable String displayName) {
        execute(ApiClient.get().api().meetingToken(room, displayName), grant);
    }

    public void clearGrant() {
        grant.setValue(null);
    }
}
