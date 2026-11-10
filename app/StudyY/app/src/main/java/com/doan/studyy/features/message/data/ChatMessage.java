package com.doan.studyy.features.message.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.Serializable;
import java.util.Objects;

/**
 * Model biểu diễn một tin nhắn trong phòng trò chuyện.
 */
public class ChatMessage implements Serializable {

    private final String id;
    private final String senderName;
    private final String content;
    private final String timestamp;
    private final boolean isFromMe;
    private final String attachmentName;

    public ChatMessage(
            @NonNull String id,
            @NonNull String senderName,
            @NonNull String content,
            @NonNull String timestamp,
            boolean isFromMe
    ) {
        this(id, senderName, content, timestamp, isFromMe, null);
    }

    public ChatMessage(
            @NonNull String id,
            @NonNull String senderName,
            @NonNull String content,
            @NonNull String timestamp,
            boolean isFromMe,
            @Nullable String attachmentName
    ) {
        this.id = id;
        this.senderName = senderName;
        this.content = content;
        this.timestamp = timestamp;
        this.isFromMe = isFromMe;
        this.attachmentName = attachmentName;
    }

    @NonNull
    public String getId() {
        return id;
    }

    @NonNull
    public String getSenderName() {
        return senderName;
    }

    @NonNull
    public String getContent() {
        return content;
    }

    @NonNull
    public String getTimestamp() {
        return timestamp;
    }

    public boolean isFromMe() {
        return isFromMe;
    }

    @Nullable
    public String getAttachmentName() {
        return attachmentName;
    }

    public boolean hasAttachment() {
        return attachmentName != null && !attachmentName.trim().isEmpty();
    }

    @NonNull
    public String getHeaderLabel() {
        return (isFromMe ? "Bạn" : senderName) + " · " + timestamp;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ChatMessage)) return false;
        ChatMessage that = (ChatMessage) o;
        return isFromMe == that.isFromMe &&
                Objects.equals(id, that.id) &&
                Objects.equals(senderName, that.senderName) &&
                Objects.equals(content, that.content) &&
                Objects.equals(timestamp, that.timestamp) &&
                Objects.equals(attachmentName, that.attachmentName);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, senderName, content, timestamp, isFromMe, attachmentName);
    }
}
