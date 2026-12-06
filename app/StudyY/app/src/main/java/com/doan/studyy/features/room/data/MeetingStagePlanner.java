package com.doan.studyy.features.room.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Chọn bố cục phòng họp từ danh sách người tham gia. Lớp thuần (không đụng Android/LiveKit)
 * nên test được bằng JUnit.
 *
 * <p>Mỗi người là một ô (id = identity). Người khác đang chia sẻ màn hình có thêm một ô riêng
 * "màn hình của X" (id = {@code X#screen}); màn hình của chính mình không bao giờ có ô.
 *
 * <ul>
 *   <li>{@link Mode#GRID}: lưới đều; quá {@link #MAX_GRID} ô thì ô cuối là "N người khác".</li>
 *   <li>{@link Mode#FOCUS}: ô được chọn (ghim) ở ô lớn, các ô còn lại ở dải ô nhỏ.</li>
 *   <li>{@link Mode#PRESENT}: màn hình chia sẻ chiếm toàn bộ nền, mọi người ở dải ô nhỏ.</li>
 *   <li>{@link Mode#CALL}: đúng hai người - video đối phương toàn màn hình, ô tự xem nhỏ nổi.</li>
 * </ul>
 * Thứ tự ưu tiên: ghim &gt; trình chiếu &gt; gọi 1-1 &gt; lưới.
 */
public final class MeetingStagePlanner {

    /** Số ô tối đa trên lưới (kể cả ô "N người khác"). */
    public static final int MAX_GRID = 6;
    /** Số ô tối đa trên dải ô nhỏ (kể cả ô "N người khác"). */
    public static final int MAX_STRIP = 6;

    private static final String SCREEN_SUFFIX = "#screen";

    public enum Mode { GRID, FOCUS, PRESENT, CALL }

    public static final class Member {
        @NonNull
        public final String id;
        public final boolean local;
        public final boolean sharing;

        public Member(@NonNull String id, boolean local, boolean sharing) {
            this.id = id;
            this.local = local;
            this.sharing = sharing;
        }
    }

    public static final class Plan {
        @NonNull
        public final Mode mode;
        /** Ô ở vị trí lớn (FOCUS / PRESENT / CALL); null ở GRID. Có thể là ô màn hình. */
        @Nullable
        public final String mainId;
        /** Ô lớn đang là ô màn hình chia sẻ. */
        public final boolean mainShowsScreen;
        /** Người khác đang chia sẻ mà ta chưa thoát xem; null nếu không có. */
        @Nullable
        public final String presenterId;
        /** Ô tự xem nhỏ nổi (CALL). */
        @Nullable
        public final String pipId;
        @NonNull
        public final List<String> grid;
        public final int gridOverflow;
        @NonNull
        public final List<String> strip;
        public final int stripOverflow;

        Plan(@NonNull Mode mode, @Nullable String mainId, @Nullable String presenterId,
             @Nullable String pipId, @NonNull List<String> grid, int gridOverflow,
             @NonNull List<String> strip, int stripOverflow) {
            this.mode = mode;
            this.mainId = mainId;
            this.mainShowsScreen = mainId != null && isScreen(mainId);
            this.presenterId = presenterId;
            this.pipId = pipId;
            this.grid = grid;
            this.gridOverflow = gridOverflow;
            this.strip = strip;
            this.stripOverflow = stripOverflow;
        }
    }

    private MeetingStagePlanner() {
    }

    /** Id của ô màn hình chia sẻ thuộc người {@code personId}. */
    @NonNull
    public static String screenId(@NonNull String personId) {
        return personId + SCREEN_SUFFIX;
    }

    public static boolean isScreen(@NonNull String tileId) {
        return tileId.endsWith(SCREEN_SUFFIX);
    }

    /** Id người của một ô (ô người thì chính nó, ô màn hình thì chủ của nó). */
    @NonNull
    public static String personOf(@NonNull String tileId) {
        return isScreen(tileId)
                ? tileId.substring(0, tileId.length() - SCREEN_SUFFIX.length()) : tileId;
    }

    /** Giữ id đã ghim chỉ khi ô đó còn tồn tại (người còn trong phòng / còn chia sẻ). */
    @Nullable
    public static String resolvePinned(@NonNull List<Member> members, @Nullable String pinned) {
        if (pinned == null) {
            return null;
        }
        return tileIds(members).contains(pinned) ? pinned : null;
    }

    /** Giữ "đã thoát xem" chỉ khi người đó vẫn đang chia sẻ; hết chia sẻ thì lần sau xem lại được. */
    @Nullable
    public static String resolveDismissed(@NonNull List<Member> members,
                                          @Nullable String dismissed) {
        if (dismissed == null) {
            return null;
        }
        for (Member m : members) {
            if (m.id.equals(dismissed) && m.sharing && !m.local) {
                return dismissed;
            }
        }
        return null;
    }

    @NonNull
    public static Plan plan(@NonNull List<Member> members, @Nullable String pinned,
                            @Nullable String dismissedShare) {
        List<String> tiles = tileIds(members);
        String pin = pinned != null && tiles.contains(pinned) ? pinned : null;
        String presenter = findPresenter(members, dismissedShare);

        if (pin != null) {
            List<String> others = without(tiles, pin);
            return new Plan(Mode.FOCUS, pin, presenter, null,
                    Collections.<String>emptyList(), 0, cap(others, MAX_STRIP),
                    overflow(others, MAX_STRIP));
        }
        if (presenter != null) {
            String main = screenId(presenter);
            List<String> others = without(tiles, main);
            return new Plan(Mode.PRESENT, main, presenter, null,
                    Collections.<String>emptyList(), 0, cap(others, MAX_STRIP),
                    overflow(others, MAX_STRIP));
        }
        if (members.size() == 2 && tiles.size() == 2) {
            Member a = members.get(0);
            Member b = members.get(1);
            if (a.local != b.local) {
                Member self = a.local ? a : b;
                Member other = a.local ? b : a;
                return new Plan(Mode.CALL, other.id, null, self.id,
                        Collections.<String>emptyList(), 0,
                        Collections.<String>emptyList(), 0);
            }
        }
        return new Plan(Mode.GRID, null, null, null, cap(tiles, MAX_GRID),
                overflow(tiles, MAX_GRID), Collections.<String>emptyList(), 0);
    }

    /** Số cột lưới: 1-2 ô xếp dọc, từ 3 ô trở lên chia hai cột. */
    public static int gridColumns(int tiles) {
        return tiles <= 2 ? 1 : 2;
    }

    /** Chỉ bố cục toàn màn hình mới ẩn được phần tử nổi; lưới thì thanh luôn hiện. */
    public static boolean canHideOverlays(@NonNull Mode mode) {
        return mode != Mode.GRID;
    }

    /** Mọi ô theo thứ tự: người, rồi (nếu có) ô màn hình của người đó ngay sau. */
    @NonNull
    private static List<String> tileIds(@NonNull List<Member> members) {
        List<String> out = new ArrayList<>();
        for (Member m : members) {
            out.add(m.id);
            if (m.sharing && !m.local) {
                out.add(screenId(m.id));
            }
        }
        return out;
    }

    @Nullable
    private static String findPresenter(@NonNull List<Member> members,
                                        @Nullable String dismissed) {
        for (Member m : members) {
            if (m.sharing && !m.local && !m.id.equals(dismissed)) {
                return m.id;
            }
        }
        return null;
    }

    @NonNull
    private static List<String> without(@NonNull List<String> ids, @NonNull String skip) {
        List<String> out = new ArrayList<>(ids);
        out.remove(skip);
        return out;
    }

    /** Vừa khít {@code max} ô; quá thì chừa một ô cho "N người khác". */
    @NonNull
    private static List<String> cap(@NonNull List<String> ids, int max) {
        if (ids.size() <= max) {
            return ids;
        }
        return new ArrayList<>(ids.subList(0, max - 1));
    }

    private static int overflow(@NonNull List<String> ids, int max) {
        return ids.size() <= max ? 0 : ids.size() - (max - 1);
    }
}
