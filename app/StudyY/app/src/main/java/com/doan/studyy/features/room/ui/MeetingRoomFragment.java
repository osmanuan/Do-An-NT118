package com.doan.studyy.features.room.ui;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.projection.MediaProjectionManager;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.data.local.pref.SessionManager;
import com.doan.studyy.data.model.GroupRemote;
import com.doan.studyy.data.model.MeetingGrant;
import com.doan.studyy.databinding.S12MeetingRoomFragmentBinding;
import com.doan.studyy.databinding.S12MeetingSettingsSheetBinding;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.doan.studyy.databinding.S12MeetingTileBinding;
import com.doan.studyy.features.group.data.GroupState;
import com.doan.studyy.features.room.data.MeetingClient;
import com.doan.studyy.features.room.data.MeetingStagePlanner;
import com.doan.studyy.features.room.viewmodel.MeetingRoomViewModel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Màn "Phòng gọi" kiểu Meet: vào phòng LiveKit của nhóm đang chọn, bật/tắt mic, camera,
 * chia sẻ màn hình. Cuộc gọi sống ngoài vòng đời màn hình (mở Menu/Thiết bị không ngắt cuộc
 * gọi); chỉ nút "Thoát" hoặc Back + xác nhận mới rời phòng.
 *
 * <p>Bố cục do {@link MeetingStagePlanner} quyết định: lưới chia đều, tập trung một người
 * (chạm ô để ghim) kèm dải ô nhỏ, trình chiếu toàn màn hình khi có người chia sẻ, và cuộc gọi
 * 1-1 với ô tự xem nổi kéo thả được. Ở các bố cục toàn màn hình, chạm ô lớn để ẩn/hiện các
 * phần tử nổi.
 */
public final class MeetingRoomFragment extends BaseScreenFragment {

    private static final String KEY_MAIN = "m";
    private static final String KEY_PIP = "p";

    /** Một ô đang hiện trên sân khấu và dữ liệu cần để vẽ nó. */
    private static final class Slot {
        final S12MeetingTileBinding tile;
        Slot(@NonNull S12MeetingTileBinding tile) {
            this.tile = tile;
        }
    }

    /** Mô tả ô cần có sau lần render này. */
    private static final class Spec {
        final ViewGroup container;
        @Nullable final String personId;
        final boolean preferScreen;
        final int more;
        Spec(@NonNull ViewGroup container, @Nullable String personId, boolean preferScreen,
             int more) {
            this.container = container;
            this.personId = personId;
            this.preferScreen = preferScreen;
            this.more = more;
        }
    }

    private MeetingRoomViewModel viewModel;
    private S12MeetingRoomFragmentBinding binding;
    private String roomName;
    private final Map<String, Slot> slots = new HashMap<>();
    @Nullable
    private AlertDialog dialog;

    @Nullable
    private BottomSheetDialog settingsSheet;
    @Nullable
    private String pinnedId;
    @Nullable
    private String dismissedShare;
    private boolean overlaysHidden;
    @Nullable
    private MeetingStagePlanner.Mode lastMode;

    // Ô tự xem nổi: 0 = trên-trái, 1 = trên-phải, 2 = dưới-trái, 3 = dưới-phải.
    private int pipCorner = 1;
    @Nullable
    private String pipPersonId;
    private boolean pipDragging;
    private float dragDownX;
    private float dragDownY;
    private float dragStartTx;
    private float dragStartTy;
    private boolean dragMoved;

    private final ActivityResultLauncher<String> audioPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                MeetingPip.setSuppressed(false);
                if (!granted && getContext() != null) {
                    Toast.makeText(requireContext(),
                            "Chưa cấp quyền micro nên bạn chỉ nghe được.",
                            Toast.LENGTH_LONG).show();
                }
                connect();
            });

    /** Xin quyền Bluetooth rồi mở cài đặt dù được hay không (từ chối thì chỉ thiếu loa Bluetooth). */
    private final ActivityResultLauncher<String> bluetoothPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                MeetingPip.setSuppressed(false);
                if (binding != null) {
                    showSettings();
                }
            });

    private final ActivityResultLauncher<String> cameraPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                MeetingPip.setSuppressed(false);
                if (granted) {
                    MeetingClient.toggleCamera();
                } else if (getContext() != null) {
                    Toast.makeText(requireContext(), "Chưa cấp quyền camera.",
                            Toast.LENGTH_SHORT).show();
                }
            });

    private final ActivityResultLauncher<Intent> screenCapture =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                MeetingPip.setSuppressed(false);
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    MeetingClient.startScreenShare(result.getData());
                } else if (getContext() != null) {
                    Toast.makeText(requireContext(), "Bạn đã từ chối chia sẻ màn hình.",
                            Toast.LENGTH_SHORT).show();
                }
            });

    private final MeetingClient.Listener listener = new MeetingClient.Listener() {
        @Override
        public void onShareFailed(@NonNull String message) {
            if (getContext() != null) {
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
            }
        }

        @Override
        public void onChanged() {
            if (binding != null) {
                render();
            }
        }

        @Override
        public void onFailed(@NonNull String message) {
            if (getContext() != null) {
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                NavHostFragment.findNavController(MeetingRoomFragment.this).popBackStack();
            }
        }
    };

    public MeetingRoomFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(MeetingRoomViewModel.class);

        GroupRemote group = GroupState.current();
        if (group == null) {
            NavHostFragment.findNavController(this).popBackStack();
            return;
        }
        binding = S12MeetingRoomFragmentBinding.bind(view);
        roomName = "group-" + group.getId();
        binding.tvMeetingRoomTitle.setText(group.getName());

        binding.btnMeetingMic.setOnClickListener(v -> MeetingClient.toggleMic());
        binding.btnMeetingCamera.setOnClickListener(v -> toggleCamera());
        binding.btnMeetingLeave.setOnClickListener(v -> leaveNow());
        binding.btnMeetingShare.setOnClickListener(v -> toggleShare());
        // Back chỉ rời màn hình, cuộc gọi vẫn chạy (có dải "Đang trong cuộc gọi" để quay lại);
        // muốn ngắt cuộc gọi thì bấm nút "Thoát".
        binding.btnBack.setOnClickListener(v -> leaveScreen());
        binding.ivMeetingSettings.setOnClickListener(v -> showSettings());
        binding.ivMeetingFlipCamera.setOnClickListener(v -> MeetingClient.flipCamera());
        binding.btnMeetingExitView.setOnClickListener(v -> exitView());
        setupPipDrag();
        // Chat của nhóm đang gọi; cuộc gọi vẫn chạy nền khi sang màn chat.
        binding.btnMeetingChat.setOnClickListener(v -> NavRoutes.navigate(
                NavHostFragment.findNavController(this), R.id.cl_message_chat_root));
        requireActivity().getOnBackPressedDispatcher().addCallback(
                getViewLifecycleOwner(),
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        leaveScreen();
                    }
                });

        viewModel.getGrant().observe(getViewLifecycleOwner(), r -> {
            if (r == null || !r.isSuccess() || r.getData() == null) {
                return;
            }
            MeetingGrant g = r.getData();
            viewModel.clearGrant();
            MeetingClient.join(requireContext().getApplicationContext(),
                    g.getUrl(), g.getToken(), roomName);
        });
        viewModel.getError().observe(getViewLifecycleOwner(), e -> {
            if (e != null) {
                Toast.makeText(requireContext(), e.getUserMessage(), Toast.LENGTH_LONG).show();
                viewModel.clearError();
                if (!MeetingClient.isActive()) {
                    NavHostFragment.findNavController(this).popBackStack();
                }
            }
        });

        MeetingClient.setListener(listener);

        if (MeetingClient.isActive() && !roomName.equals(MeetingClient.currentRoom())) {
            // Đang gọi ở nhóm khác: hỏi trước khi chuyển, không trộn người của hai phòng.
            confirmSwitchRoom();
            return;
        }
        render();

        if (MeetingClient.isActive() && roomName.equals(MeetingClient.currentRoom())) {
            return; // quay lại từ Menu/Thiết bị: cuộc gọi đang chạy
        }
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED) {
            connect();
        } else {
            MeetingPip.setSuppressed(true);
            audioPermission.launch(Manifest.permission.RECORD_AUDIO);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        MeetingPip.setRoomVisible(true);
    }

    @Override
    public void onPause() {
        MeetingPip.setRoomVisible(false);
        super.onPause();
    }

    /** Rời màn hình nhưng giữ cuộc gọi đang chạy. */
    private void leaveScreen() {
        NavHostFragment.findNavController(this).popBackStack();
    }

    @Override
    public void onDestroyView() {
        MeetingPip.setRoomVisible(false);
        // Hộp thoại xin quyền có thể không bao giờ trả kết quả nếu màn bị hủy giữa chừng.
        MeetingPip.setSuppressed(false);
        if (settingsSheet != null) {
            settingsSheet.dismiss();
            settingsSheet = null;
        }
        MeetingClient.clearListener(listener);
        if (dialog != null) {
            dialog.dismiss();
            dialog = null;
        }
        releaseAllSlots();
        binding = null;
        super.onDestroyView();
    }

    private void connect() {
        if (viewModel == null || MeetingClient.isActive()) {
            return;
        }
        viewModel.requestGrant(roomName, SessionManager.get().getUserName());
    }

    /** Đang trong cuộc gọi của nhóm khác: rời cuộc gọi đó để vào phòng này, hoặc quay lại. */
    private void confirmSwitchRoom() {
        dialog = new AlertDialog.Builder(requireContext())
                .setTitle("Bạn đang trong cuộc gọi khác")
                .setMessage("Vào phòng này sẽ rời cuộc gọi của nhóm kia.")
                .setCancelable(false)
                .setPositiveButton("Chuyển phòng", (d, w) -> {
                    MeetingClient.leave();
                    if (binding != null) {
                        render();
                        if (ContextCompat.checkSelfPermission(requireContext(),
                                Manifest.permission.RECORD_AUDIO)
                                == PackageManager.PERMISSION_GRANTED) {
                            connect();
                        } else {
                            MeetingPip.setSuppressed(true);
                            audioPermission.launch(Manifest.permission.RECORD_AUDIO);
                        }
                    }
                })
                .setNegativeButton("Ở lại cuộc gọi cũ", (d, w) ->
                        NavHostFragment.findNavController(this).popBackStack())
                .show();
    }

    private void toggleCamera() {
        if (!MeetingClient.isActive()) {
            return;
        }
        if (MeetingClient.isCameraOn()
                || ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            MeetingClient.toggleCamera();
        } else {
            MeetingPip.setSuppressed(true);
            cameraPermission.launch(Manifest.permission.CAMERA);
        }
    }

    private void toggleShare() {
        if (!MeetingClient.isActive()) {
            return;
        }
        if (MeetingClient.isScreenSharing()) {
            MeetingClient.stopScreenShare();
            return;
        }
        MediaProjectionManager mpm = (MediaProjectionManager) requireContext()
                .getSystemService(Context.MEDIA_PROJECTION_SERVICE);
        if (mpm != null) {
            MeetingPip.setSuppressed(true);
            screenCapture.launch(mpm.createScreenCaptureIntent());
        }
    }

    private void confirmLeave() {
        if (!MeetingClient.isActive()) {
            NavHostFragment.findNavController(this).popBackStack();
            return;
        }
        dialog = new AlertDialog.Builder(requireContext())
                .setTitle("Rời phòng gọi?")
                .setMessage("Bạn sẽ ngắt cuộc gọi với mọi người trong phòng.")
                .setPositiveButton("Rời phòng", (d, w) -> leaveNow())
                .setNegativeButton("Ở lại", null)
                .show();
    }

    private void leaveNow() {
        // Trả renderer trước khi room bị giải phóng.
        releaseAllSlots();
        MeetingClient.leave();
        NavHostFragment.findNavController(this).popBackStack();
    }

    // ---- Tương tác với sân khấu -------------------------------------------------------

    /** Chạm ô nhỏ/ô lưới: ghim người đó lên ô lớn. */
    private void pin(@NonNull String id) {
        pinnedId = id;
        render();
    }

    /** Nút "Thoát xem": rời khỏi màn hình đang được trình chiếu, hoặc bỏ ghim. */
    private void exitView() {
        MeetingStagePlanner.Plan plan = currentPlan();
        if (plan == null) {
            return;
        }
        if (plan.mainShowsScreen && plan.mainId != null) {
            dismissedShare = MeetingStagePlanner.personOf(plan.mainId);
        }
        pinnedId = null;
        render();
    }

    private void toggleOverlays() {
        overlaysHidden = !overlaysHidden;
        render();
    }

    @Nullable
    private MeetingStagePlanner.Plan currentPlan() {
        List<MeetingStagePlanner.Member> members = members(MeetingClient.people());
        if (members.isEmpty()) {
            return null;
        }
        return MeetingStagePlanner.plan(members, pinnedId, dismissedShare);
    }

    @NonNull
    private static List<MeetingStagePlanner.Member> members(
            @NonNull List<MeetingClient.Person> people) {
        List<MeetingStagePlanner.Member> out = new ArrayList<>();
        for (MeetingClient.Person p : people) {
            out.add(new MeetingStagePlanner.Member(p.identity, p.local, p.screenOn));
        }
        return out;
    }

    // ---- Vẽ ---------------------------------------------------------------------------

    private void render() {
        boolean active = MeetingClient.isActive();
        List<MeetingClient.Person> people = new ArrayList<>(MeetingClient.people());
        Map<String, MeetingClient.Person> byId = new HashMap<>();
        for (MeetingClient.Person p : people) {
            byId.put(p.identity, p);
        }

        binding.tvMeetingRoomSubtitle.setText(active
                ? "Phòng nhóm · " + people.size() + " người" : "Đang kết nối…");
        styleControl(binding.btnMeetingMic, binding.tvMeetingMicLabel,
                MeetingClient.isMicOn(), "Mic", "Mic tắt");
        styleControl(binding.btnMeetingCamera, binding.tvMeetingCameraLabel,
                MeetingClient.isCameraOn(), "Camera", "Camera tắt");
        styleControl(binding.btnMeetingShare, binding.tvMeetingShareLabel,
                MeetingClient.isScreenSharing(), "Dừng chia sẻ", "Chia sẻ");

        List<MeetingStagePlanner.Member> members = members(people);
        pinnedId = MeetingStagePlanner.resolvePinned(members, pinnedId);
        dismissedShare = MeetingStagePlanner.resolveDismissed(members, dismissedShare);
        if (members.isEmpty()) {
            releaseAllSlots();
            showContainers(null);
            return;
        }
        MeetingStagePlanner.Plan plan =
                MeetingStagePlanner.plan(members, pinnedId, dismissedShare);
        if (plan.mode != lastMode) {
            overlaysHidden = false; // đổi bố cục thì hiện lại thanh điều khiển
            lastMode = plan.mode;
        }

        // Các ô cần có (theo thứ tự hiện), key ổn định theo vai trò + người để khỏi nháy video.
        Map<String, Spec> want = new LinkedHashMap<>();
        switch (plan.mode) {
            case GRID:
                for (String id : plan.grid) {
                    want.put("g:" + id, new Spec(binding.glMeetingGrid, id, false, 0));
                }
                if (plan.gridOverflow > 0) {
                    want.put("g:more", new Spec(binding.glMeetingGrid, null, false,
                            plan.gridOverflow));
                }
                break;
            case FOCUS:
            case PRESENT:
                want.put(KEY_MAIN, new Spec(binding.flMeetingMain, plan.mainId,
                        plan.mainShowsScreen, 0));
                for (String id : plan.strip) {
                    want.put("s:" + id, new Spec(binding.llMeetingStrip, id, false, 0));
                }
                if (plan.stripOverflow > 0) {
                    want.put("s:more", new Spec(binding.llMeetingStrip, null, false,
                            plan.stripOverflow));
                }
                break;
            case CALL:
            default:
                want.put(KEY_MAIN, new Spec(binding.flMeetingMain, plan.mainId, false, 0));
                want.put(KEY_PIP, new Spec(binding.flMeetingPip, plan.pipId, false, 0));
                break;
        }

        // Gỡ ô không còn dùng (và trả renderer của chúng).
        for (Iterator<Map.Entry<String, Slot>> it = slots.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<String, Slot> e = it.next();
            if (!want.containsKey(e.getKey())) {
                removeSlot(e.getValue());
                it.remove();
            }
        }

        showContainers(plan);

        int gridCount = want.size();
        int cols = MeetingStagePlanner.gridColumns(gridCount);
        int rows = Math.max(1, (gridCount + cols - 1) / cols);
        if (plan.mode == MeetingStagePlanner.Mode.GRID) {
            binding.glMeetingGrid.setColumnCount(cols);
            binding.glMeetingGrid.setRowCount(rows);
        }

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        int index = 0;
        int stripIndex = 0;
        for (Map.Entry<String, Spec> e : want.entrySet()) {
            String key = e.getKey();
            Spec spec = e.getValue();
            Slot slot = slots.get(key);
            if (slot == null) {
                slot = new Slot(S12MeetingTileBinding.inflate(inflater, spec.container, false));
                slots.put(key, slot);
            }
            View root = slot.tile.getRoot();
            if (spec.container == binding.glMeetingGrid) {
                place(spec.container, root, index, gridParams(index, cols));
            } else if (spec.container == binding.llMeetingStrip) {
                place(spec.container, root, stripIndex++, stripParams());
            } else {
                place(spec.container, root, 0, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT));
            }
            index++;
            bindSlot(slot, key, spec, byId, plan);
        }
    }

    private void showContainers(@Nullable MeetingStagePlanner.Plan plan) {
        MeetingStagePlanner.Mode mode = plan == null ? MeetingStagePlanner.Mode.GRID : plan.mode;
        boolean hidden = overlaysHidden && MeetingStagePlanner.canHideOverlays(mode);
        boolean grid = mode == MeetingStagePlanner.Mode.GRID;
        boolean wide = mode == MeetingStagePlanner.Mode.FOCUS
                || mode == MeetingStagePlanner.Mode.PRESENT;

        binding.glMeetingGrid.setVisibility(grid ? View.VISIBLE : View.GONE);
        binding.flMeetingMain.setVisibility(grid ? View.GONE : View.VISIBLE);
        binding.flMeetingPip.setVisibility(
                mode == MeetingStagePlanner.Mode.CALL ? View.VISIBLE : View.GONE);
        boolean hasStrip = wide && plan != null
                && (!plan.strip.isEmpty() || plan.stripOverflow > 0);
        binding.hsvMeetingStrip.setVisibility(hasStrip && !hidden ? View.VISIBLE : View.GONE);
        binding.llMeetingTop.setVisibility(hidden ? View.GONE : View.VISIBLE);
        binding.llBottomControls.setVisibility(hidden ? View.GONE : View.VISIBLE);
        binding.llMeetingExitView.setVisibility(wide ? View.VISIBLE : View.GONE);
        binding.tvMeetingExitViewLabel.setText(
                plan != null && plan.mainShowsScreen ? "Thoát xem" : "Bỏ ghim");
        binding.ivMeetingFlipCamera.setVisibility(
                MeetingClient.isCameraOn() ? View.VISIBLE : View.GONE);

        // Đang ở cửa sổ nổi (PiP): bỏ hết phần tử điều khiển, chỉ còn hình.
        // Trạng thái thật của Activity, không dùng cờ tĩnh (đóng cửa sổ nổi bằng X có thể
        // không báo "ra khỏi PiP" kịp, khiến lần mở phòng sau mất hết nút điều khiển).
        boolean pip = isAdded() && requireActivity().isInPictureInPictureMode();
        if (pip) {
            binding.llMeetingTop.setVisibility(View.GONE);
            binding.llBottomControls.setVisibility(View.GONE);
            binding.hsvMeetingStrip.setVisibility(View.GONE);
            binding.flMeetingPip.setVisibility(View.GONE);
        }
        // Đặt ô tự xem vào góc sau khi bố cục xong; không đụng vào khi đang kéo.
        if (!pipDragging && binding.flMeetingPip.getVisibility() == View.VISIBLE) {
            binding.flMeetingPip.post(() -> {
                if (binding != null && !pipDragging) {
                    applyPipCorner(false);
                }
            });
        }
    }

    private void bindSlot(@NonNull Slot slot, @NonNull String key, @NonNull Spec spec,
                          @NonNull Map<String, MeetingClient.Person> byId,
                          @NonNull MeetingStagePlanner.Plan plan) {
        S12MeetingTileBinding t = slot.tile;
        View root = t.getRoot();
        boolean isMain = KEY_MAIN.equals(key);
        boolean isPip = KEY_PIP.equals(key);

        if (isMain) {
            // Ô lớn phủ toàn màn hình: không bo góc.
            root.setBackgroundColor(0xFF0B1020);
            root.setClipToOutline(false);
        }

        if (spec.more > 0) {
            MeetingClient.releaseVideo(t.trvMeetingVideo);
            t.trvMeetingVideo.setVisibility(View.GONE);
            t.flMeetingAvatarBox.setVisibility(View.GONE);
            t.tvMeetingParticipantName.setVisibility(View.GONE);
            t.vMeetingSpeaking.setVisibility(View.GONE);
            t.tvMeetingTileMore.setVisibility(View.VISIBLE);
            t.tvMeetingTileMore.setText(spec.more + " người khác");
            root.setOnTouchListener(null);
            root.setOnClickListener(null);
            root.setClickable(false);
            return;
        }

        final String tileId = spec.personId;
        MeetingClient.Person p = tileId == null
                ? null : byId.get(MeetingStagePlanner.personOf(tileId));
        if (p == null) {
            return;
        }
        // Ô màn hình chia sẻ là ô riêng của người đó; ô người chỉ vẽ camera.
        boolean screenTile = MeetingStagePlanner.isScreen(tileId);
        t.tvMeetingTileMore.setVisibility(View.GONE);
        String name = p.name.isEmpty() ? p.identity : p.name;
        StringBuilder label = new StringBuilder();
        if (screenTile) {
            label.append("Màn hình của ").append(p.local ? name + " (Bạn)" : name);
        } else {
            label.append(p.local ? name + " (Bạn)" : name);
            if (!p.micOn) {
                label.append(" · tắt mic");
            }
        }
        t.tvMeetingParticipantName.setText(label);
        t.tvMeetingParticipantName.setVisibility(isPip ? View.GONE : View.VISIBLE);
        t.tvMeetingParticipantInitials.setText(
                name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase());

        boolean hasVideo = MeetingClient.bindVideo(t.trvMeetingVideo, p.identity, screenTile);
        t.trvMeetingVideo.setVisibility(hasVideo ? View.VISIBLE : View.GONE);
        t.flMeetingAvatarBox.setVisibility(hasVideo ? View.GONE : View.VISIBLE);
        t.vMeetingSpeaking.setVisibility(
                p.speaking && !isMain && !screenTile ? View.VISIBLE : View.GONE);

        final String id = tileId;
        if (isMain) {
            root.setOnTouchListener(null);
            root.setClickable(true);
            // Chạm ô lớn: ẩn/hiện phần tử nổi (lưới thì không có ô lớn nên không vào đây).
            root.setOnClickListener(v -> toggleOverlays());
        } else if (isPip) {
            // Chạm/kéo do khung chứa (flMeetingPip) xử lý một lần duy nhất; ô con không nhận
            // chạm để khỏi mất trạng thái kéo mỗi lần render lại (tiếng nói đổi liên tục).
            root.setOnClickListener(null);
            root.setOnTouchListener(null);
            root.setClickable(false);
            pipPersonId = id;
        } else {
            root.setOnTouchListener(null);
            root.setClickable(true);
            root.setOnClickListener(v -> pin(id));
        }
    }

    /**
     * Kéo ô tự xem bám theo ngón tay; thả ra thì hít vào góc gần nhất trong 4 góc (trên-trái,
     * trên-phải, dưới-trái, dưới-phải). Chạm nhẹ (không kéo) thì ghim chính mình.
     *
     * <p>Trạng thái kéo nằm trong field và listener gắn một lần lên khung chứa, nên việc vẽ lại
     * giữa lúc kéo không làm ô nhảy.
     */
    @SuppressWarnings("ClickableViewAccessibility")
    private void setupPipDrag() {
        final View pip = binding.flMeetingPip;
        final int slop = ViewConfiguration.get(requireContext()).getScaledTouchSlop();
        pip.setOnTouchListener((v, ev) -> {
            View parent = (View) pip.getParent();
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    dragDownX = ev.getRawX();
                    dragDownY = ev.getRawY();
                    dragStartTx = pip.getTranslationX();
                    dragStartTy = pip.getTranslationY();
                    dragMoved = false;
                    pipDragging = true;
                    pip.animate().cancel();
                    ((ViewGroup) parent).requestDisallowInterceptTouchEvent(true);
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    float dx = ev.getRawX() - dragDownX;
                    float dy = ev.getRawY() - dragDownY;
                    if (!dragMoved && Math.abs(dx) < slop && Math.abs(dy) < slop) {
                        return true;
                    }
                    dragMoved = true;
                    // Ô bám đúng vị trí ngón tay, chỉ giới hạn trong khung chứa.
                    float tx = dragStartTx + dx;
                    float ty = dragStartTy + dy;
                    tx = Math.max(-pip.getLeft(), Math.min(tx, parent.getWidth() - pip.getRight()));
                    ty = Math.max(-pip.getTop(), Math.min(ty, parent.getHeight() - pip.getBottom()));
                    pip.setTranslationX(tx);
                    pip.setTranslationY(ty);
                    return true;
                }
                case MotionEvent.ACTION_UP:
                    pipDragging = false;
                    if (dragMoved) {
                        pipCorner = nearestCorner(pip, parent);
                        applyPipCorner(true);
                    } else if (pipPersonId != null) {
                        pin(pipPersonId);
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    pipDragging = false;
                    applyPipCorner(true);
                    return true;
                default:
                    return true;
            }
        });
    }

    /** Góc gần tâm ô nhất: 0 trên-trái, 1 trên-phải, 2 dưới-trái, 3 dưới-phải. */
    private int nearestCorner(@NonNull View pip, @NonNull View parent) {
        float cx = pip.getLeft() + pip.getTranslationX() + pip.getWidth() / 2f;
        float cy = pip.getTop() + pip.getTranslationY() + pip.getHeight() / 2f;
        boolean right = cx > parent.getWidth() / 2f;
        boolean bottom = cy > parent.getHeight() / 2f;
        return (bottom ? 2 : 0) + (right ? 1 : 0);
    }

    /** Đưa ô tự xem về góc {@link #pipCorner}, tránh thanh trên và thanh điều khiển. */
    private void applyPipCorner(boolean animate) {
        if (binding == null) {
            return;
        }
        final View pip = binding.flMeetingPip;
        View parent = (View) pip.getParent();
        if (pip.getVisibility() != View.VISIBLE || parent.getWidth() == 0 || pip.getWidth() == 0) {
            return;
        }
        int margin = dp(12);
        boolean controls = binding.llBottomControls.getVisibility() == View.VISIBLE
                && binding.llBottomControls.getTop() > 0;
        boolean top = binding.llMeetingTop.getVisibility() == View.VISIBLE;
        int minTop = top ? binding.llMeetingTop.getBottom() + dp(4) : margin + dp(24);
        int maxBottom = controls
                ? binding.llBottomControls.getTop() - dp(8) : parent.getHeight() - margin;

        float left = (pipCorner & 1) == 0 ? margin : parent.getWidth() - pip.getWidth() - margin;
        float topY = (pipCorner & 2) == 0 ? minTop : maxBottom - pip.getHeight();
        float tx = left - pip.getLeft();
        float ty = topY - pip.getTop();
        if (animate) {
            pip.animate().translationX(tx).translationY(ty).setDuration(180).start();
        } else {
            pip.animate().cancel();
            pip.setTranslationX(tx);
            pip.setTranslationY(ty);
        }
    }

    @NonNull
    private GridLayout.LayoutParams gridParams(int index, int cols) {
        GridLayout.LayoutParams lp = new GridLayout.LayoutParams(
                GridLayout.spec(index / cols, 1, GridLayout.FILL, 1f),
                GridLayout.spec(index % cols, 1, GridLayout.FILL, 1f));
        lp.width = 0;
        lp.height = 0;
        int gap = dp(4);
        lp.setMargins(gap, gap, gap, gap);
        return lp;
    }

    @NonNull
    private LinearLayout.LayoutParams stripParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(84), dp(112));
        lp.setMarginEnd(dp(8));
        return lp;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    /** Đặt ô vào đúng vị trí trong container; chỉ gắn lại khi thật sự lệch chỗ. */
    private static void place(@NonNull ViewGroup container, @NonNull View view, int index,
                              @NonNull ViewGroup.LayoutParams lp) {
        if (view.getParent() == container && container.indexOfChild(view) == index) {
            view.setLayoutParams(lp);
            return;
        }
        if (view.getParent() != null) {
            ((ViewGroup) view.getParent()).removeView(view);
        }
        // Ô lớn và ô nổi chỉ có một con.
        if (container instanceof FrameLayout && container.getChildCount() > 0) {
            container.removeAllViews();
        }
        container.addView(view, Math.min(index, container.getChildCount()), lp);
    }

    private void removeSlot(@NonNull Slot slot) {
        MeetingClient.releaseVideo(slot.tile.trvMeetingVideo);
        ViewGroup parent = (ViewGroup) slot.tile.getRoot().getParent();
        if (parent != null) {
            parent.removeView(slot.tile.getRoot());
        }
    }

    private void releaseAllSlots() {
        for (Slot s : slots.values()) {
            removeSlot(s);
        }
        slots.clear();
    }

    /** Nút bật = nền xanh + chữ trắng đậm; nút tắt = nền xám xanh + chữ nhạt. */
    private void styleControl(@NonNull View button, @NonNull TextView label, boolean on,
                              @NonNull String onText, @NonNull String offText) {
        button.setBackgroundResource(on
                ? R.drawable.bg_rectangle_24radius_blue_primary
                : R.drawable.bg_rectangle_24radius_navy_blue);
        label.setText(on ? onText : offText);
        label.setTextColor(on ? 0xFFF5F7FF : 0xFFB8C2E0);
        label.setTypeface(null, on ? Typeface.BOLD : Typeface.NORMAL);
    }

    /** Bottom sheet cài đặt: mic, tắt nghe, âm thanh khi chia sẻ, thiết bị âm thanh, chất lượng hình. */
    private void showSettings() {
        // Android 12+: không có quyền này thì danh sách thiết bị không có tai nghe/loa Bluetooth.
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S
                && ContextCompat.checkSelfPermission(requireContext(),
                        Manifest.permission.BLUETOOTH_CONNECT)
                != PackageManager.PERMISSION_GRANTED) {
            MeetingPip.setSuppressed(true);
            bluetoothPermission.launch(Manifest.permission.BLUETOOTH_CONNECT);
            return;
        }
        BottomSheetDialog sheet = new BottomSheetDialog(requireContext());
        settingsSheet = sheet;
        S12MeetingSettingsSheetBinding sb =
                S12MeetingSettingsSheetBinding.inflate(getLayoutInflater());
        sheet.setContentView(sb.getRoot());
        // Nền sheet do layout tự vẽ (bo góc trên).
        View bottom = sheet.findViewById(com.google.android.material.R.id.design_bottom_sheet);
        if (bottom != null) {
            bottom.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        }

        boolean active = MeetingClient.isActive();
        sb.swMeetingMic.setEnabled(active);
        sb.swMeetingMic.setChecked(MeetingClient.isMicOn());
        sb.swMeetingMic.setOnClickListener(v -> MeetingClient.toggleMic());

        sb.swMeetingDeafen.setChecked(MeetingClient.isDeafened());
        sb.swMeetingDeafen.setOnCheckedChangeListener((b, on) -> MeetingClient.setDeafened(on));

        sb.swMeetingShareAudio.setChecked(MeetingClient.isShareAudio());
        sb.swMeetingShareAudio.setOnCheckedChangeListener((b, on) ->
                MeetingClient.setShareAudio(on));

        // Danh sách thiết bị âm thanh ra do hệ thống báo (loa trong/ngoài, Bluetooth, tai nghe).
        List<String> outputs = MeetingClient.audioOutputs();
        sb.tvMeetingOutputEmpty.setVisibility(outputs.isEmpty() ? View.VISIBLE : View.GONE);
        int current = MeetingClient.currentAudioOutput();
        for (int i = 0; i < outputs.size(); i++) {
            android.widget.RadioButton rb = new android.widget.RadioButton(requireContext());
            rb.setId(View.generateViewId());
            rb.setText(outputs.get(i));
            rb.setTextColor(0xFFF5F7FF);
            rb.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 14);
            rb.setMinHeight(dp(40));
            rb.setChecked(i == current);
            final int index = i;
            rb.setOnClickListener(v -> MeetingClient.selectAudioOutput(index));
            sb.rgMeetingOutput.addView(rb);
        }

        int q = MeetingClient.getQuality();
        sb.rbMeetingQLow.setChecked(q == MeetingClient.QUALITY_LOW);
        sb.rbMeetingQMedium.setChecked(q == MeetingClient.QUALITY_MEDIUM);
        sb.rbMeetingQHigh.setChecked(q == MeetingClient.QUALITY_HIGH);
        sb.rgMeetingQuality.setOnCheckedChangeListener((g, id) -> {
            if (id == sb.rbMeetingQLow.getId()) {
                MeetingClient.setQuality(MeetingClient.QUALITY_LOW);
            } else if (id == sb.rbMeetingQMedium.getId()) {
                MeetingClient.setQuality(MeetingClient.QUALITY_MEDIUM);
            } else {
                MeetingClient.setQuality(MeetingClient.QUALITY_HIGH);
            }
        });

        sb.tvMeetingSheetMembers.setOnClickListener(v -> {
            sheet.dismiss();
            showParticipants();
        });
        sb.tvMeetingSheetDevices.setOnClickListener(v -> {
            sheet.dismiss();
            NavRoutes.navigate(NavHostFragment.findNavController(this),
                    R.id.cl_meeting_devices_root);
        });
        sheet.show();
    }

    private void showParticipants() {
        List<MeetingClient.Person> people = MeetingClient.people();
        if (people.isEmpty()) {
            Toast.makeText(requireContext(), "Bạn chưa ở trong cuộc gọi",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        String[] rows = new String[people.size()];
        for (int i = 0; i < rows.length; i++) {
            MeetingClient.Person p = people.get(i);
            String name = p.name.isEmpty() ? p.identity : p.name;
            rows[i] = (p.local ? name + " (Bạn)" : name) + (p.micOn ? "" : " · tắt mic");
        }
        dialog = new AlertDialog.Builder(requireContext())
                .setTitle(rows.length + " người trong cuộc gọi")
                .setItems(rows, null)
                .setPositiveButton("Đóng", null)
                .show();
    }
}
