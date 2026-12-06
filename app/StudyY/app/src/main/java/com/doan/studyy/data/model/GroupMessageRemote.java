package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/** Tin nhan nhom, khop {@code MessageView}. */
public final class GroupMessageRemote {

    @SerializedName("id")
    private long id;

    @SerializedName("senderName")
    @Nullable
    private String senderName;

    @SerializedName("content")
    @Nullable
    private String content;

    /** ISO-8601 (UTC). */
    @SerializedName("createdAt")
    @Nullable
    private String createdAt;

    @SerializedName("mine")
    private boolean mine;

    @SerializedName("senderUserId")
    private long senderUserId;

    /** Da bi nguoi gui thu hoi: noi dung rong, khong con tep. */
    @SerializedName("deleted")
    private boolean deleted;

    @SerializedName("attachmentName")
    @Nullable
    private String attachmentName;

    @SerializedName("attachmentType")
    @Nullable
    private String attachmentType;

    @SerializedName("attachmentSize")
    @Nullable
    private Integer attachmentSize;

    public long getSenderUserId() {
        return senderUserId;
    }

    public boolean isDeleted() {
        return deleted;
    }

    @Nullable
    public String getAttachmentName() {
        return attachmentName;
    }

    @Nullable
    public String getAttachmentType() {
        return attachmentType;
    }

    public int getAttachmentSize() {
        return attachmentSize == null ? 0 : attachmentSize;
    }

    public boolean hasAttachment() {
        return !deleted && attachmentName != null;
    }

    public boolean isImage() {
        return hasAttachment() && attachmentType != null && attachmentType.startsWith("image/");
    }

    public long getId() {
        return id;
    }

    @NonNull
    public String getSenderName() {
        return senderName == null ? "" : senderName;
    }

    @NonNull
    public String getContent() {
        return content == null ? "" : content;
    }

    @Nullable
    public String getCreatedAt() {
        return createdAt;
    }

    public boolean isMine() {
        return mine;
    }
}
