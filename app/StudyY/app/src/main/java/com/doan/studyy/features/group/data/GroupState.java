package com.doan.studyy.features.group.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.data.model.GroupRemote;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Nhóm đang mở (giữ giữa các màn) và lọc/sắp xếp danh sách nhóm phía máy. */
public final class GroupState {

    public enum Sort { AZ, ZA, NEWEST, OLDEST, MOST, LEAST }

    @Nullable
    private static GroupRemote current;

    private GroupState() {
    }

    public static void set(@Nullable GroupRemote group) {
        current = group;
    }

    @Nullable
    public static GroupRemote current() {
        return current;
    }

    /** Id nhóm đang mở, 0 nếu chưa chọn. */
    public static long currentId() {
        return current == null ? 0 : current.getId();
    }

    /** Lọc theo từ khóa trong tên và sắp xếp. */
    @NonNull
    public static List<GroupRemote> filter(
            @NonNull List<GroupRemote> source, @Nullable String query, @NonNull Sort sort) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<GroupRemote> out = new ArrayList<>();
        for (GroupRemote g : source) {
            if (g.getName().toLowerCase(Locale.ROOT).contains(q)) {
                out.add(g);
            }
        }
        Comparator<GroupRemote> cmp;
        switch (sort) {
            case ZA:
                cmp = (a, b) -> b.getName().compareToIgnoreCase(a.getName());
                break;
            case NEWEST:
                cmp = (a, b) -> Long.compare(b.getId(), a.getId());
                break;
            case OLDEST:
                cmp = (a, b) -> Long.compare(a.getId(), b.getId());
                break;
            case MOST:
                cmp = (a, b) -> Long.compare(b.getMemberCount(), a.getMemberCount());
                break;
            case LEAST:
                cmp = (a, b) -> Long.compare(a.getMemberCount(), b.getMemberCount());
                break;
            case AZ:
            default:
                cmp = (a, b) -> a.getName().compareToIgnoreCase(b.getName());
                break;
        }
        Collections.sort(out, cmp);
        return out;
    }
}
