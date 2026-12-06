package com.doan.studyy.features.message.ui;

import android.content.ContentResolver;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.data.local.pref.SessionManager;
import com.doan.studyy.data.model.GroupMessageRemote;
import com.doan.studyy.data.model.GroupRemote;
import com.doan.studyy.databinding.S11MessageChatFragmentBinding;
import com.doan.studyy.databinding.S11MessageChatItemBinding;
import com.doan.studyy.features.group.data.GroupState;
import com.doan.studyy.features.group.viewmodel.GroupHubViewModel;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Màn "Trò chuyện" của nhóm đang mở: tải tin nhắn thật, gửi tin và tệp, thu hồi tin của mình
 * (nhấn giữ), và hỏi tin mới mỗi {@value #POLL_MS} ms khi màn hình còn hiển thị.
 *
 * <p>Mỗi lần hỏi lấy lại các tin mới nhất rồi đối chiếu theo id: tin mới thì thêm vào, tin đã có
 * thì cập nhật (để thấy tin bị người khác thu hồi). Ô nhập luôn nằm trên bàn phím.
 */
public final class MessageChatFragment extends BaseScreenFragment {

    private static final long POLL_MS = 3000;
    private static final int MAX_FILE_BYTES = 5 * 1024 * 1024;
    private static final ExecutorService IO = Executors.newFixedThreadPool(2);

    private final Handler handler = new Handler(Looper.getMainLooper());
    private GroupHubViewModel vm;
    private S11MessageChatFragmentBinding binding;
    private long groupId;
    private boolean polling;

    /** Hàng đã vẽ theo id tin nhắn, để cập nhật tại chỗ khi tin bị thu hồi. */
    private final Map<Long, S11MessageChatItemBinding> rows = new HashMap<>();
    /** Id các tin đã thu hồi (đã thấy), để bản trả về cũ không hồi sinh tin. */
    private final Set<Long> recalled = new HashSet<>();
    /** Tin đã tải ảnh (hoặc đang tải), để không tải lại mỗi lần hỏi. */
    private final Set<Long> imageRequested = new HashSet<>();
    /** Chữ vừa gửi, trả lại ô nhập nếu gửi lỗi. */
    @Nullable
    private String pendingText;
    @Nullable
    private GroupMessageRemote pendingDownload;

    private final ActivityResultLauncher<String> filePicker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::onFilePicked);

    private final ActivityResultLauncher<String> saveTarget =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("*/*"),
                    this::onSaveTarget);

    private final Runnable poll = new Runnable() {
        @Override
        public void run() {
            if (binding == null || !polling) {
                return;
            }
            vm.loadMessages(groupId, null);
            handler.postDelayed(this, POLL_MS);
        }
    };

    public MessageChatFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        vm = new ViewModelProvider(this).get(GroupHubViewModel.class);

        GroupRemote group = GroupState.current();
        if (group == null) {
            Toast.makeText(requireContext(), "Chưa chọn nhóm", Toast.LENGTH_SHORT).show();
            return;
        }
        binding = S11MessageChatFragmentBinding.bind(view);
        groupId = group.getId();

        binding.tvMessageChatTitle.setText(group.getName());
        binding.tvMessageChatSubtitle.setText(group.getMemberCount() + " thành viên");
        // Màn cài đặt chat chưa có chức năng thật.
        binding.ivMessageChatSettings.setVisibility(View.GONE);

        binding.llMessagesContainer.removeAllViews();
        rows.clear();
        imageRequested.clear();

        setupKeyboardInsets();

        binding.ivMessageAttach.setOnClickListener(v -> filePicker.launch("*/*"));
        binding.ivMessageSend.setOnClickListener(v -> {
            String text = binding.etMessageInput.getText().toString().trim();
            if (text.isEmpty()) {
                return;
            }
            pendingText = text;
            binding.etMessageInput.setText("");
            vm.send(groupId, text);
        });

        vm.messages.observe(getViewLifecycleOwner(), r -> {
            if (r == null || !r.isSuccess() || r.getData() == null) {
                return;
            }
            reconcile(r.getData());
        });
        vm.sent.observe(getViewLifecycleOwner(), r -> {
            if (r == null || r.isLoading()) {
                return;
            }
            if (r.isSuccess() && r.getData() != null) {
                pendingText = null;
                reconcile(Collections.singletonList(r.getData()));
            } else if (r.isError()) {
                Toast.makeText(requireContext(), r.getErrorMessage(), Toast.LENGTH_SHORT).show();
                // Gửi lỗi: trả chữ lại ô nhập (nếu bạn chưa gõ gì mới) để khỏi mất.
                if (pendingText != null && binding.etMessageInput.getText().length() == 0) {
                    binding.etMessageInput.setText(pendingText);
                    binding.etMessageInput.setSelection(pendingText.length());
                }
                pendingText = null;
            }
            vm.consume(vm.sent);
        });
        vm.recalled.observe(getViewLifecycleOwner(), r -> {
            if (r == null || r.isLoading()) {
                return;
            }
            if (r.isSuccess() && r.getData() != null) {
                reconcile(Collections.singletonList(r.getData()));
            } else if (r.isError()) {
                Toast.makeText(requireContext(), r.getErrorMessage(), Toast.LENGTH_SHORT).show();
            }
            vm.consume(vm.recalled);
        });

        vm.loadMessages(groupId, null);
    }

    /**
     * Bàn phím hiện thì đẩy cả màn lên để ô nhập nằm ngay trên bàn phím (Activity vẽ tràn viền
     * nên hệ thống không tự thu nhỏ cửa sổ). Phần thanh điều hướng đã được Activity chừa sẵn.
     */
    private void setupKeyboardInsets() {
        final View root = binding.getRoot();
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            int extra = Math.max(0, ime.bottom - bars.bottom);
            if (v.getPaddingBottom() != extra) {
                v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), extra);
                scrollToEnd();
            }
            return insets;
        });
        ViewCompat.requestApplyInsets(root);
    }

    @Override
    public void onStart() {
        super.onStart();
        polling = true;
        handler.postDelayed(poll, POLL_MS);
    }

    @Override
    public void onStop() {
        polling = false;
        handler.removeCallbacks(poll);
        super.onStop();
    }

    @Override
    public void onDestroyView() {
        handler.removeCallbacks(poll);
        if (binding != null) {
            ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), null);
        }
        rows.clear();
        recalled.clear();
        imageRequested.clear();
        binding = null;
        super.onDestroyView();
    }

    // ---- Danh sách tin ---------------------------------------------------------------------

    /** Thêm tin mới (theo id tăng dần) và cập nhật các tin đã có (thu hồi). */
    private void reconcile(@NonNull List<GroupMessageRemote> items) {
        if (binding == null) {
            return;
        }
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        boolean addedAtEnd = false;
        for (GroupMessageRemote m : items) {
            // Đã thu hồi thì không bao giờ quay lại (một lần hỏi chậm có thể về sau lần thu hồi).
            if (!m.isDeleted() && recalled.contains(m.getId())) {
                continue;
            }
            if (m.isDeleted()) {
                recalled.add(m.getId());
            }
            S11MessageChatItemBinding row = rows.get(m.getId());
            if (row == null) {
                row = S11MessageChatItemBinding.inflate(inflater, binding.llMessagesContainer, false);
                // Chèn đúng thứ tự id: tin của người khác đến trước tin mình vừa gửi vẫn
                // nằm đúng chỗ thay vì bị bỏ qua.
                int index = 0;
                for (Long id : rows.keySet()) {
                    if (id < m.getId()) {
                        index++;
                    }
                }
                rows.put(m.getId(), row);
                binding.llMessagesContainer.addView(row.getRoot(), index);
                if (index == rows.size() - 1) {
                    addedAtEnd = true;
                }
            }
            bind(row, m);
        }
        if (addedAtEnd) {
            scrollToEnd();
        }
    }

    private void scrollToEnd() {
        if (binding == null) {
            return;
        }
        binding.scrollMessages.post(() -> {
            if (binding != null) {
                binding.scrollMessages.fullScroll(View.FOCUS_DOWN);
            }
        });
    }

    private void bind(@NonNull S11MessageChatItemBinding row, @NonNull GroupMessageRemote m) {
        boolean mine = m.isMine();
        String who = mine ? "Bạn" : m.getSenderName();
        row.tvMessageSenderInfo.setText(who + " · " + time(m.getCreatedAt()));

        String initialSource = mine && SessionManager.get().getUserName() != null
                ? SessionManager.get().getUserName() : m.getSenderName();
        row.tvMessageAvatar.setText(initialSource == null || initialSource.trim().isEmpty()
                ? "?" : initialSource.trim().substring(0, 1).toUpperCase(Locale.getDefault()));

        // Tin của mình căn phải (avatar ở cuối hàng), của người khác căn trái.
        android.widget.LinearLayout rowView = (android.widget.LinearLayout) row.getRoot();
        rowView.setGravity(mine ? Gravity.END | Gravity.TOP : Gravity.START | Gravity.TOP);
        View avatar = row.flMessageAvatar;
        int wantIndex = mine ? rowView.getChildCount() - 1 : 0;
        if (rowView.indexOfChild(avatar) != wantIndex) {
            rowView.removeView(avatar);
            rowView.addView(avatar, wantIndex);
        }
        row.llMessageBubbleContainer.setBackgroundResource(mine
                ? R.drawable.bg_rectangle_16radius_blue_light
                : R.drawable.bg_rectangle_16radius_white_stroke_slate_border);

        if (m.isDeleted()) {
            row.tvMessageContent.setVisibility(View.VISIBLE);
            row.tvMessageContent.setText("Tin nhắn đã được thu hồi");
            row.tvMessageContent.setTypeface(null, Typeface.ITALIC);
            row.tvMessageContent.setAlpha(0.6f);
            row.ivMessageImage.setVisibility(View.GONE);
            row.tvMessageFile.setVisibility(View.GONE);
            row.llMessageBubbleContainer.setOnClickListener(null);
            row.llMessageBubbleContainer.setOnLongClickListener(null);
            row.llMessageBubbleContainer.setClickable(false);
            return;
        }

        row.tvMessageContent.setTypeface(null, Typeface.NORMAL);
        row.tvMessageContent.setAlpha(1f);
        row.tvMessageContent.setText(m.getContent());
        row.tvMessageContent.setVisibility(m.getContent().isEmpty() ? View.GONE : View.VISIBLE);

        if (m.hasAttachment()) {
            if (m.isImage()) {
                row.tvMessageFile.setVisibility(View.GONE);
                row.ivMessageImage.setVisibility(View.VISIBLE);
                loadImage(row, m);
                row.ivMessageImage.setOnClickListener(v -> askSave(m));
            } else {
                row.ivMessageImage.setVisibility(View.GONE);
                row.tvMessageFile.setVisibility(View.VISIBLE);
                row.tvMessageFile.setText("📎 " + m.getAttachmentName() + " · "
                        + size(m.getAttachmentSize()));
                row.tvMessageFile.setOnClickListener(v -> askSave(m));
            }
        } else {
            row.ivMessageImage.setVisibility(View.GONE);
            row.tvMessageFile.setVisibility(View.GONE);
        }

        // Nhấn giữ tin của mình để thu hồi.
        if (mine) {
            View.OnLongClickListener l = v -> {
                confirmRecall(m);
                return true;
            };
            row.llMessageBubbleContainer.setOnLongClickListener(l);
            row.ivMessageImage.setOnLongClickListener(l);
            row.tvMessageFile.setOnLongClickListener(l);
            row.tvMessageContent.setOnLongClickListener(l);
        } else {
            row.llMessageBubbleContainer.setOnLongClickListener(null);
            row.ivMessageImage.setOnLongClickListener(null);
            row.tvMessageFile.setOnLongClickListener(null);
            row.tvMessageContent.setOnLongClickListener(null);
        }
    }

    private void confirmRecall(@NonNull GroupMessageRemote m) {
        if (getContext() == null) {
            return;
        }
        new AlertDialog.Builder(requireContext())
                .setTitle("Thu hồi tin nhắn?")
                .setMessage("Mọi người trong nhóm sẽ thấy tin này đã được thu hồi.")
                .setPositiveButton("Thu hồi", (d, w) -> vm.recall(groupId, m.getId()))
                .setNegativeButton("Hủy", null)
                .show();
    }

    // ---- Gửi tệp ---------------------------------------------------------------------------

    private void onFilePicked(@Nullable Uri uri) {
        if (uri == null || getContext() == null) {
            return;
        }
        final android.content.Context app = requireContext().getApplicationContext();
        final String name = displayName(app.getContentResolver(), uri);
        final String type = app.getContentResolver().getType(uri);
        // Chú thích đi trong URL nên giới hạn ngắn (khớp máy chủ), cắt phần dư thay vì báo lỗi.
        String typed = binding == null ? "" : binding.etMessageInput.getText().toString().trim();
        final String caption = typed.length() > 300 ? typed.substring(0, 300) : typed;
        IO.execute(() -> {
            byte[] data = readLimited(app.getContentResolver(), uri);
            handler.post(() -> {
                if (binding == null) {
                    return;
                }
                if (data == null) {
                    Toast.makeText(requireContext(), "Không đọc được tệp", Toast.LENGTH_SHORT).show();
                } else if (data.length > MAX_FILE_BYTES) {
                    Toast.makeText(requireContext(), "Tệp tối đa 5 MB", Toast.LENGTH_SHORT).show();
                } else if (data.length == 0) {
                    Toast.makeText(requireContext(), "Tệp rỗng", Toast.LENGTH_SHORT).show();
                } else {
                    binding.etMessageInput.setText("");
                    vm.sendFile(groupId, name, caption.trim().isEmpty() ? null : caption.trim(),
                            type == null ? "application/octet-stream" : type, data);
                }
            });
        });
    }

    /** Đọc tối đa {@code MAX_FILE_BYTES + 1} byte; null nếu không đọc được. */
    @Nullable
    private static byte[] readLimited(@NonNull ContentResolver resolver, @NonNull Uri uri) {
        try (InputStream in = resolver.openInputStream(uri)) {
            if (in == null) {
                return null;
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
                if (out.size() > MAX_FILE_BYTES) {
                    break;
                }
            }
            return out.toByteArray();
        } catch (IOException | SecurityException e) {
            return null;
        }
    }

    @NonNull
    private static String displayName(@NonNull ContentResolver resolver, @NonNull Uri uri) {
        try (Cursor c = resolver.query(uri, new String[]{OpenableColumns.DISPLAY_NAME},
                null, null, null)) {
            if (c != null && c.moveToFirst()) {
                String n = c.getString(0);
                if (n != null && !n.isEmpty()) {
                    return n;
                }
            }
        } catch (RuntimeException ignored) {
            // dùng tên mặc định bên dưới
        }
        String last = uri.getLastPathSegment();
        return last == null || last.isEmpty() ? "tep" : last;
    }

    // ---- Tải tệp / ảnh ---------------------------------------------------------------------

    private void loadImage(@NonNull S11MessageChatItemBinding row, @NonNull GroupMessageRemote m) {
        if (!imageRequested.add(m.getId())) {
            return;
        }
        final long id = m.getId();
        final long gid = groupId;
        IO.execute(() -> {
            final byte[] data = ApiClient.get().api().groupMessageFileBytes(gid, id, MAX_FILE_BYTES);
            Bitmap bmp = data == null ? null : decode(data, 600);
            handler.post(() -> {
                S11MessageChatItemBinding current = rows.get(id);
                if (binding == null || current == null) {
                    return;
                }
                if (bmp == null) {
                    // Mạng lỗi (data null) thì lần hỏi sau thử lại; giải mã hỏng thì giữ nguyên
                    // dấu "đã thử" để không tải lại tệp 5 MB mỗi 3 giây.
                    if (data == null) {
                        imageRequested.remove(id);
                    }
                    return;
                }
                current.ivMessageImage.setImageBitmap(bmp);
            });
        });
    }

    @Nullable
    private static Bitmap decode(@NonNull byte[] data, int maxSide) {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(data, 0, data.length, bounds);
        int sample = 1;
        while (bounds.outWidth / (sample * 2) >= maxSide && bounds.outHeight / (sample * 2) >= maxSide) {
            sample *= 2;
        }
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        return BitmapFactory.decodeByteArray(data, 0, data.length, opts);
    }

    private void askSave(@NonNull GroupMessageRemote m) {
        pendingDownload = m;
        saveTarget.launch(m.getAttachmentName() == null ? "tep" : m.getAttachmentName());
    }

    private void onSaveTarget(@Nullable Uri uri) {
        final GroupMessageRemote m = pendingDownload;
        pendingDownload = null;
        if (uri == null || m == null || getContext() == null) {
            return;
        }
        final android.content.Context app = requireContext().getApplicationContext();
        final long gid = groupId;
        IO.execute(() -> {
            byte[] data = ApiClient.get().api().groupMessageFileBytes(gid, m.getId(), MAX_FILE_BYTES);
            boolean ok = false;
            if (data != null) {
                try (OutputStream out = app.getContentResolver().openOutputStream(uri)) {
                    if (out != null) {
                        out.write(data);
                        ok = true;
                    }
                } catch (IOException | SecurityException ignored) {
                    ok = false;
                }
            }
            final boolean saved = ok;
            handler.post(() -> Toast.makeText(app,
                    saved ? "Đã lưu tệp" : "Không tải được tệp (có thể đã bị thu hồi)",
                    Toast.LENGTH_SHORT).show());
        });
    }

    // ---- Định dạng -------------------------------------------------------------------------

    @NonNull
    private static String size(int bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        if (bytes < 1024 * 1024) {
            return String.format(Locale.getDefault(), "%.0f KB", bytes / 1024.0);
        }
        return String.format(Locale.getDefault(), "%.1f MB", bytes / (1024.0 * 1024.0));
    }

    /** ISO UTC (vd 2026-12-04T11:09:09Z) sang giờ máy HH:mm. */
    @NonNull
    private static String time(@Nullable String iso) {
        if (iso == null || iso.length() < 19) {
            return "";
        }
        try {
            SimpleDateFormat in = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
            in.setTimeZone(TimeZone.getTimeZone("UTC"));
            Date d = in.parse(iso.substring(0, 19));
            return d == null ? "" : new SimpleDateFormat("HH:mm", Locale.getDefault()).format(d);
        } catch (java.text.ParseException e) {
            return "";
        }
    }
}
