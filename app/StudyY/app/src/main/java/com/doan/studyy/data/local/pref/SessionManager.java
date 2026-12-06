package com.doan.studyy.data.local.pref;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.network.TokenStore;
import com.doan.studyy.core.utils.Constants;
import com.doan.studyy.data.model.AuthSession;
import com.doan.studyy.data.local.db.StudyYDb;
import com.doan.studyy.features.calendar.data.CalendarRepository;
import com.doan.studyy.features.flashcard.data.FlashcardImageLoader;

import java.io.File;

/**
 * Luu JWT access token, refresh token va user id vao {@code SharedPreferences}
 * de giu trang thai dang nhap khi tat app mo lai.
 *
 * <p>Day la implementation that cua {@link TokenStore}. Tang network chi biet
 * interface do, nen phan refresh token kiem thu duoc tren JVM.
 *
 * <p>Duoc tao mot lan trong {@code StudyYApplication} va truyen vao
 * {@code ApiClient.install(...)}.
 */
public final class SessionManager implements TokenStore {

    private static volatile SessionManager instance;

    private final Context appContext;
    private final SharedPreferences prefs;

    public SessionManager(@NonNull Context context) {
        this.appContext = context.getApplicationContext();
        this.prefs = appContext.getSharedPreferences(Constants.PREF_NAME, Context.MODE_PRIVATE);
    }

    /**
     * Instance dung chung. Phai duoc khoi tao truoc qua {@link #install(Context)}
     * trong {@code StudyYApplication.onCreate()}.
     */
    @NonNull
    public static SessionManager get() {
        SessionManager current = instance;
        if (current == null) {
            throw new IllegalStateException(
                    "SessionManager chưa được khởi tạo. Gọi SessionManager.install(context) trước."
            );
        }
        return current;
    }

    @NonNull
    public static SessionManager install(@NonNull Context context) {
        SessionManager created = new SessionManager(context);
        instance = created;
        return created;
    }

    @Nullable
    @Override
    public String getAccessToken() {
        return emptyToNull(prefs.getString(Constants.KEY_ACCESS_TOKEN, null));
    }

    @Nullable
    @Override
    public String getRefreshToken() {
        return emptyToNull(prefs.getString(Constants.KEY_REFRESH_TOKEN, null));
    }

    @NonNull
    public String getTokenType() {
        return prefs.getString(Constants.KEY_TOKEN_TYPE, "Bearer");
    }

    /** Thoi diem access token het han (epoch millis), 0 neu chua co. */
    public long getExpiresAt() {
        return prefs.getLong(Constants.KEY_EXPIRES_AT, 0L);
    }

    /** True khi access token con han (tru 30 giay de tranh gui request vua het). */
    public boolean isAccessTokenValid() {
        long expiresAt = getExpiresAt();
        return expiresAt > 0 && System.currentTimeMillis() < expiresAt - 30_000L;
    }

    @Override
    public void saveSession(@NonNull AuthSession session) {
        long expiresAt = session.getExpiresInSeconds() > 0
                ? System.currentTimeMillis() + session.getExpiresInSeconds() * 1000L
                : 0L;

        prefs.edit()
                .putString(Constants.KEY_ACCESS_TOKEN, session.getAccessToken())
                .putString(Constants.KEY_REFRESH_TOKEN, session.getRefreshToken())
                .putString(Constants.KEY_TOKEN_TYPE, session.getTokenType())
                .putLong(Constants.KEY_EXPIRES_AT, expiresAt)
                .apply();
    }

    /** Luu id nguoi dung de cac man hinh khac biet minh dang xem ai. */
    public void saveUserId(long userId) {
        prefs.edit().putLong(Constants.KEY_USER_ID, userId).apply();
    }

    public long getUserId() {
        return prefs.getLong(Constants.KEY_USER_ID, 0L);
    }

    /**
     * Luu ten hien thi va chu viet tat de avatar o header cac tab hien dung.
     *
     * <p>Goi moi khi server tra ve ho so: sau dang nhap, {@code GET /auth/me},
     * va {@code PUT /users/me}. Khong co buoc nay thi moi tab phai tu goi
     * {@code /auth/me} chi de lay hai chu cai.
     */
    public void saveUserIdentity(@Nullable String displayName, @Nullable String initials) {

        SharedPreferences.Editor editor = prefs.edit();

        if (displayName == null || displayName.trim().isEmpty()) {
            editor.remove(Constants.KEY_USER_NAME);
        } else {
            editor.putString(Constants.KEY_USER_NAME, displayName.trim());
        }

        if (initials == null || initials.trim().isEmpty()) {
            editor.remove(Constants.KEY_USER_INITIALS);
        } else {
            editor.putString(Constants.KEY_USER_INITIALS, initials.trim());
        }

        editor.apply();
    }

    /** Ten hien thi da luu; null khi chua biet (vi du vua cai app, chua goi API). */
    @Nullable
    public String getUserName() {
        return emptyToNull(prefs.getString(Constants.KEY_USER_NAME, null));
    }

    /** Chu viet tat cho avatar; null khi chua biet. */
    @Nullable
    public String getUserInitials() {
        return emptyToNull(prefs.getString(Constants.KEY_USER_INITIALS, null));
    }

    @Override
    public boolean isLoggedIn() {
        String access = getAccessToken();
        return access != null && !access.isEmpty();
    }

    /** True khi co refresh token, tuc la con co the xin access token moi. */
    public boolean canRefresh() {
        String refresh = getRefreshToken();
        return refresh != null && !refresh.isEmpty();
    }

    @Override
    public void clear() {
        // Giu lai khong xoa toan bo file de sau nay con key khac (cai dat, theme...);
        // chi xoa dung cac key cua phien dang nhap.
        prefs.edit()
                .remove(Constants.KEY_ACCESS_TOKEN)
                .remove(Constants.KEY_REFRESH_TOKEN)
                .remove(Constants.KEY_TOKEN_TYPE)
                .remove(Constants.KEY_EXPIRES_AT)
                .remove(Constants.KEY_USER_ID)
                .remove(Constants.KEY_USER_NAME)
                .remove(Constants.KEY_USER_INITIALS)
                .apply();

        // Cuoc goi va nhom dang mo la cua tai khoan vua thoat: ngat mic va khong de ban sau thay.
        com.doan.studyy.features.room.data.MeetingClient.leave();
        com.doan.studyy.features.group.data.GroupState.set(null);

        // Lich luu cuc bo la cua tai khoan vua thoat: khong de nguoi dang nhap sau thay hoac day len.
        CalendarRepository.get(appContext).clear();

        // De, ket qua va flashcard cuc bo cung la cua tai khoan vua thoat.
        FlashcardImageLoader.clear();
        new Thread(() -> {
            try {
                StudyYDb.getInstance(appContext).clearAllTables();
            } catch (RuntimeException ignored) {
                // DB chua mo duoc thi cung khong co gi de lo.
            }
            File[] images = new File(appContext.getFilesDir(), "flashcard_images").listFiles();
            if (images != null) {
                for (File f : images) {
                    //noinspection ResultOfMethodCallIgnored
                    f.delete();
                }
            }
        }, "clear-local-data").start();
    }

    @Nullable
    private static String emptyToNull(@Nullable String value) {
        return value == null || value.isEmpty() ? null : value;
    }
}
