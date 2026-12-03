package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

/**
 * Trang ket qua cua Test service (Spring {@code Page}). Doc {@code content} va
 * {@code totalElements}; dang {@code PagedModel} (khoi {@code page}) cung duoc chap nhan.
 */
public final class TestPage<T> {

    @SerializedName("content")
    @Nullable
    private List<T> content;

    @SerializedName("totalElements")
    private long totalElements;

    @SerializedName("page")
    @Nullable
    private PageInfo page;

    @NonNull
    public List<T> getContent() {
        return content == null ? new ArrayList<>() : content;
    }

    public long getTotalElements() {
        return page != null && totalElements == 0 ? page.totalElements : totalElements;
    }

    private static final class PageInfo {
        @SerializedName("totalElements")
        long totalElements;
    }
}
