package com.doan.studyy.features.auth.data;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;
import androidx.credentials.exceptions.NoCredentialException;
import androidx.core.content.ContextCompat;

import com.doan.studyy.core.utils.Constants;
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;

import java.util.concurrent.Executor;

/**
 * Lay Google ID token bang Credential Manager (Android 4.4+, khong can
 * {@code GoogleSignInClient} cu).
 *
 * <p>ID token tra ve co {@code aud} = Web Client ID. Backend kiem tra chu ky
 * bang JWKS cua Google va so {@code aud} voi cau hinh
 * {@code app.google.client-id}, nen **bat buoc** truyen dung Web Client ID —
 * dung Client ID dang "Android" se bi tu choi.
 *
 * <p>Day la lop duy nhat cham vao Credential Manager. Ket qua tra ve qua
 * {@link Callback} tren main thread, giong moi callback Android khac.
 *
 * <h3>Vi sao phai co watchdog</h3>
 * <p>Credential Manager tren Android 14+ **uy thac** viec chon tai khoan cho
 * dich vu cua he dieu hanh. May vivo cai {@code com.vivo.credentialmanager}
 * lam provider mac dinh, va tien trinh do bi he thong kill ngay khi khoi dong
 * ({@code am_kill: ... error during init}). Khi dich vu chet truoc khi tra ket
 * qua, {@code getCredentialAsync} **khong bao gio** goi callback — khong ket
 * qua, khong loi. Neu khong co watchdog thi nut Google bi disable vinh vien va
 * nguoi dung khong nhan duoc bat ky phan hoi nao.
 *
 * <p>Watchdog chi bao "provider khong phan hoi" khi **app dang o foreground**:
 * neu bang chon tai khoan that su dang mo thi activity cua app da bi pause, va
 * watchdog chi cho them thay vi bao loi oan.
 */
public final class GoogleSignInClient {

    private static final String TAG = "GoogleSignIn";

    /**
     * Cho provider toi da bao lau khi app van dang o foreground.
     *
     * <p>Bang chon tai khoan that su hien ra trong khoang ~1 giay; 4 giay la
     * du de loai bo do tre mang va van du ngan de nguoi dung khong phai cho.
     */
    private static final long PROVIDER_TIMEOUT_MILLIS = 4_000L;

    /** Chu ky kiem tra lai trang thai foreground. */
    private static final long PROVIDER_POLL_MILLIS = 1_000L;

    /**
     * Cho them bao lau sau khi bang chon da dong ma chua co ket qua.
     *
     * <p>Callback cua Credential Manager va su kien activity resume khong den
     * cung mot luc; 1,5 giay du de khong cat ngang mot ket qua hop le.
     */
    private static final long PROVIDER_CLOSE_GRACE_MILLIS = 1_500L;

    /**
     * Tong thoi gian toi da cho mot lan chon tai khoan.
     *
     * <p>Provider con song thi activity cua app bi pause, watchdog chi cho
     * tiep. Con so nay chi de khong cho vo han khi may roi vao trang thai la.
     */
    private static final long PROVIDER_MAX_WAIT_MILLIS = 90_000L;

    /** Ket qua tra ve cho Fragment. */
    public interface Callback {

        /** Co ID token de doi sang phien StudyY. */
        void onToken(@NonNull String idToken);

        /**
         * Nguoi dung dong bang chon tai khoan. Khong phai loi — khong hien
         * thong bao do.
         */
        void onCancelled();

        /** Loi that: chua cau hinh, may khong co Google Play Services, ... */
        void onError(@NonNull String message);

        /**
         * Credential Manager khong tra ve ket qua nao.
         *
         * <p>Dau hieu cua provider bi he thong kill (xem javadoc lop). Nguoi
         * goi nen chuyen sang duong khac — {@link LegacyGoogleSignIn} — thay vi
         * bao loi.
         *
         * <p>Mac dinh bao loi de lop cu van bien dich va hanh xu an toan.
         */
        default void onProviderUnavailable() {
            onError("Không mở được bảng chọn tài khoản Google. Vui lòng thử lại.");
        }
    }

    /** Cach biet app con o foreground (bang chon tai khoan chua mo). */
    public interface Visibility {

        /** True khi activity cua app dang hien. */
        boolean isAppVisible();
    }

    /** Executor chay callback: main thread, vi Fragment cap nhat view trong do. */
    private final Executor callbackExecutor;

    private final Context appContext;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public GoogleSignInClient(@NonNull Context context) {
        this.appContext = context.getApplicationContext();
        this.callbackExecutor = ContextCompat.getMainExecutor(appContext);
    }

    /** True khi da build kem Web Client ID. */
    public static boolean isConfigured() {
        return Constants.GOOGLE_WEB_CLIENT_ID != null
                && !Constants.GOOGLE_WEB_CLIENT_ID.trim().isEmpty();
    }

    /**
     * Mo bang chon tai khoan Google.
     *
     * <p>Goi tu main thread. Callback duoc goi **dung mot lan**, tren main
     * thread.
     *
     * <p>Khong co thong tin ve foreground: watchdog coi nhu app van hien, phu
     * hop khi goi tu mot Fragment dang resumed.
     */
    public void requestIdToken(@NonNull Callback callback) {
        requestIdToken(callback, () -> true);
    }

    /**
     * Mo bang chon tai khoan Google, co watchdog biet app con hien hay khong.
     *
     * @param visibility dung de phan biet "provider chet" voi "bang chon dang
     *                   mo" — xem javadoc lop.
     */
    public void requestIdToken(@NonNull Callback callback,
                               @NonNull Visibility visibility) {

        if (!isConfigured()) {
            callback.onError(
                    "Đăng nhập Google chưa được cấu hình trong bản build này.");
            return;
        }

        Attempt attempt = new Attempt(callback, visibility);
        attempt.start();
    }

    /**
     * Mot lan xin token: gui request, chay watchdog, va dam bao callback chi
     * ban mot lan.
     */
    private final class Attempt implements CredentialManagerCallback<
            GetCredentialResponse, GetCredentialException> {

        @NonNull private final Callback callback;
        @NonNull private final Visibility visibility;

        private final long startedAt = System.currentTimeMillis();

        /** Da tra ket qua hay chua; chan callback ban hai lan. */
        private boolean delivered;

        /** Thoi diem app bi day xuong background; 0 = chua tung. */
        private long hiddenAt;

        /**
         * Thoi diem bat dau cho phep ket luan "bang chon da dong ma khong tra
         * ket qua"; 0 = chua len lich.
         */
        private long closeGraceFrom;

        Attempt(@NonNull Callback callback, @NonNull Visibility visibility) {
            this.callback = callback;
            this.visibility = visibility;
        }

        void start() {

            CredentialManager manager = CredentialManager.create(appContext);

            // "Sign in with Google": bang chon tai khoan day du cua Google
            // (moi tai khoan tren may + "Them tai khoan khac"), giong nut
            // "Tiep tuc voi Google" cua cac app lon. Khac GetGoogleIdOption, no
            // khong phu thuoc vao viec tai khoan da tung cap quyen cho app.
            GetSignInWithGoogleOption option = new GetSignInWithGoogleOption.Builder(
                    Constants.GOOGLE_WEB_CLIENT_ID).build();

            GetCredentialRequest request = new GetCredentialRequest.Builder()
                    .addCredentialOption(option)
                    .build();

            manager.getCredentialAsync(
                    appContext,
                    request,
                    null,
                    callbackExecutor,
                    this
            );

            mainHandler.postDelayed(watchdog, PROVIDER_POLL_MILLIS);
        }

        /**
         * Theo doi ba tinh huong, moi tinh huong co han rieng:
         *
         * <ol>
         *   <li>Bang chon **khong bao gio mo**: sau {@link #PROVIDER_TIMEOUT_MILLIS}
         *       van con o foreground — chuyen sang Google Sign-In cu ngay.</li>
         *   <li>Bang chon **mo roi dong ma khong tra ket qua**: app bi day
         *       xuong background roi quay lai foreground. Day la ca cua vivo:
         *       `com.vivo.credentialmanager` bi kill ngay sau khi khoi dong nen
         *       activity cua no hien ra roi bien mat, khong co callback nao.
         *       Chi cho them {@link #PROVIDER_CLOSE_GRACE_MILLIS} de bat mot
         *       ket qua ve muon, roi chuyen sang duong du phong.</li>
         *   <li>Bang chon dang mo that va nguoi dung dang chon: chi cat sau
         *       {@link #PROVIDER_MAX_WAIT_MILLIS}.</li>
         * </ol>
         *
         * <p>Truoc day tinh huong 2 cung bi xu ly nhu tinh huong 3 (cho 90
         * giay), nen tren vivo nguoi dung bam "Dang nhap voi Google" va khong
         * thay gi xay ra suot hon mot phut.
         */
        private final Runnable watchdog = new Runnable() {
            @Override
            public void run() {

                if (delivered) {
                    return;
                }

                long now = System.currentTimeMillis();
                long waited = now - startedAt;
                boolean visible = visibility.isAppVisible();

                if (!visible) {
                    if (hiddenAt == 0) {
                        hiddenAt = now;
                    }
                } else if (hiddenAt != 0 && closeGraceFrom == 0) {
                    // Vua quay lai foreground ma chua co ket qua: bang chon da
                    // dong. Cho mot nhip ngan cho callback ve muon.
                    closeGraceFrom = now;
                }

                if (closeGraceFrom != 0
                        && now - closeGraceFrom >= PROVIDER_CLOSE_GRACE_MILLIS) {
                    deliverUnavailable();
                    return;
                }

                if (waited >= PROVIDER_MAX_WAIT_MILLIS) {
                    deliverUnavailable();
                    return;
                }

                if (hiddenAt == 0 && waited >= PROVIDER_TIMEOUT_MILLIS) {
                    deliverUnavailable();
                    return;
                }

                mainHandler.postDelayed(this, PROVIDER_POLL_MILLIS);
            }
        };

        private void deliverUnavailable() {
            if (delivered) {
                return;
            }
            delivered = true;
            mainHandler.removeCallbacks(watchdog);
            Log.w(TAG, "Credential Manager khong tra ket qua trong "
                    + (System.currentTimeMillis() - startedAt) + "ms "
                    + "(provider cua he dieu hanh co the da bi kill)");
            callback.onProviderUnavailable();
        }

        @Override
        public void onResult(@NonNull GetCredentialResponse result) {
            if (delivered) {
                return;
            }
            delivered = true;
            mainHandler.removeCallbacks(watchdog);
            handleResult(result, callback);
        }

        @Override
        public void onError(@NonNull GetCredentialException e) {
            if (delivered) {
                return;
            }
            delivered = true;
            mainHandler.removeCallbacks(watchdog);
            handleError(e, callback);
        }
    }

    private static void handleResult(
            @NonNull GetCredentialResponse result,
            @NonNull Callback callback
    ) {

        if (!(result.getCredential() instanceof CustomCredential)) {
            callback.onError("Google trả về dữ liệu không nhận dạng được.");
            return;
        }

        CustomCredential credential = (CustomCredential) result.getCredential();

        if (!GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                .equals(credential.getType())) {
            callback.onError("Google trả về dữ liệu không nhận dạng được.");
            return;
        }

        try {
            GoogleIdTokenCredential googleCredential =
                    GoogleIdTokenCredential.createFrom(credential.getData());

            String idToken = googleCredential.getIdToken();

            if (idToken == null || idToken.isEmpty()) {
                callback.onError("Google không trả về mã đăng nhập. Vui lòng thử lại.");
                return;
            }

            callback.onToken(idToken);

        } catch (RuntimeException e) {
            // createFrom nem IllegalArgumentException khi payload khong dung
            // dinh dang. Log lai de con dau vet khi debug.
            Log.w(TAG, "khong doc duoc GoogleIdTokenCredential", e);
            callback.onError("Không đọc được thông tin tài khoản Google.");
        }
    }

    private static void handleError(
            @NonNull GetCredentialException e,
            @NonNull Callback callback
    ) {

        if (e instanceof GetCredentialCancellationException) {
            callback.onCancelled();
            return;
        }

        if (e instanceof NoCredentialException) {
            // Khong duoc ket luan ngay la may khong co tai khoan Google.
            //
            // Tren mot so may vivo/OriginOS, Credential Manager uy thac cho
            // provider OEM. Provider co the tra NoCredentialException du tai
            // khoan Google van ton tai va Google Play Services van san sang.
            // Neu hien thong bao ngay tai day, nguoi dung se khong bao gio
            // duoc chuyen sang man chon account quen thuoc cua Google.
            //
            // Bao cho LoginFragment dung duong Google Sign-In cu. Duong nay
            // noi truc tiep voi Google Play Services va se tu mo account
            // picker; neu GMS thuc su thieu/loi, callback legacy se tra ma
            // status cu the (1, 2, 10...) de hien thong bao dung.
            callback.onProviderUnavailable();
            return;
        }

        Log.w(TAG, "Credential Manager loi: " + e.getClass().getSimpleName(), e);
        callback.onError("Đăng nhập Google thất bại. Vui lòng thử lại.");
    }
}
