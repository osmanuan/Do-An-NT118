package com.doan.studyy.features.group.viewmodel;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.core.network.ApiService;
import com.doan.studyy.core.network.Resource;
import com.doan.studyy.data.local.pref.SessionManager;
import com.doan.studyy.data.model.GroupBlockRemote;
import com.doan.studyy.data.model.GroupMemberRemote;
import com.doan.studyy.data.model.GroupMessageRemote;
import com.doan.studyy.data.model.GroupRemote;

import java.util.List;

/**
 * ViewModel dùng chung cho các màn nhóm: danh sách, chi tiết, thành viên,
 * chặn, tin nhắn. Mỗi kết quả có LiveData riêng; màn hình gọi {@link #consume}
 * sau khi xử lý kết quả một lần (tạo/tham gia/rời) để không chạy lại khi xoay máy.
 */
public final class GroupHubViewModel extends GroupViewModel {

    public final MutableLiveData<Resource<List<GroupRemote>>> mine = new MutableLiveData<>();
    public final MutableLiveData<Resource<List<GroupRemote>>> explore = new MutableLiveData<>();
    public final MutableLiveData<Resource<GroupRemote>> group = new MutableLiveData<>();
    public final MutableLiveData<Resource<GroupRemote>> saved = new MutableLiveData<>();
    public final MutableLiveData<Resource<Void>> left = new MutableLiveData<>();
    public final MutableLiveData<Resource<List<GroupMemberRemote>>> members = new MutableLiveData<>();
    public final MutableLiveData<Resource<List<GroupBlockRemote>>> blocks = new MutableLiveData<>();
    public final MutableLiveData<Resource<Void>> blockResult = new MutableLiveData<>();
    public final MutableLiveData<Resource<List<GroupMessageRemote>>> messages = new MutableLiveData<>();
    public final MutableLiveData<Resource<GroupMessageRemote>> sent = new MutableLiveData<>();

    public GroupHubViewModel() {
        super();
    }

    private static ApiService api() {
        return ApiClient.get().api();
    }

    /** Tên hiển thị gửi kèm khi tạo/vào nhóm. */
    @Nullable
    private static String myName() {
        return SessionManager.get().getUserName();
    }

    public void loadLists() {
        execute(api().groups(true, null), mine);
        execute(api().groups(false, null), explore);
    }

    public void loadGroup(long id) {
        execute(api().group(id), group);
    }

    public void create(@NonNull String name, @Nullable String description, @Nullable Integer max,
                       @Nullable String password) {
        execute(api().createGroup(name, description, max, password, myName()), saved);
    }

    public void join(long id, @Nullable String password) {
        execute(api().joinGroup(id, password, myName()), saved);
    }

    public void joinByCode(@NonNull String code, @Nullable String password) {
        execute(api().joinGroupByCode(code, password, myName()), saved);
    }

    public void leave(long id) {
        execute(api().leaveGroup(id), left);
    }

    public void loadMembers(long id) {
        execute(api().groupMembers(id), members);
    }

    public void loadBlocks(long id) {
        execute(api().groupBlocks(id), blocks);
    }

    public void block(long id, long userId) {
        execute(api().blockGroupMember(id, userId), blockResult);
    }

    public void unblock(long id, long userId) {
        execute(api().unblockGroupMember(id, userId), blockResult);
    }

    /** {@code after} = id tin cuối đã có; null = tải tin mới nhất. */
    public void loadMessages(long id, @Nullable Long after) {
        execute(api().groupMessages(id, after), messages);
    }

    public void send(long id, @NonNull String content) {
        execute(api().sendGroupMessage(id, content), sent);
    }

    public final MutableLiveData<Resource<GroupMessageRemote>> recalled = new MutableLiveData<>();

    public void sendFile(long id, @NonNull String filename, @Nullable String caption,
                         @NonNull String contentType, @NonNull byte[] content) {
        execute(api().sendGroupFile(id, filename, caption, contentType, content), sent);
    }

    public void recall(long id, long messageId) {
        execute(api().recallGroupMessage(id, messageId), recalled);
    }

    /** Đánh dấu kết quả đã xử lý. */
    public void consume(@NonNull MutableLiveData<?> target) {
        target.setValue(null);
    }
}
