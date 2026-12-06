package com.studyy.group.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "group_messages")
public class GroupMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "group_id", nullable = false)
    private Long groupId;

    @Column(name = "sender_user_id", nullable = false)
    private Long senderUserId;

    @Column(name = "sender_name", nullable = false, length = 100)
    private String senderName;

    @Column(nullable = false, length = 2000)
    private String content;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    /** Khac null = nguoi gui da thu hoi; noi dung va file khong con duoc tra ve. */
    @Column(name = "deleted_at")
    private Instant deletedAt;

    @Column(name = "attachment_name", length = 200)
    private String attachmentName;

    @Column(name = "attachment_type", length = 100)
    private String attachmentType;

    @Column(name = "attachment_size")
    private Integer attachmentSize;

    protected GroupMessage() {
    }

    public GroupMessage(Long groupId, Long senderUserId, String senderName, String content) {
        this.groupId = groupId;
        this.senderUserId = senderUserId;
        this.senderName = senderName;
        this.content = content;
    }

    public void attach(String name, String type, int size) {
        this.attachmentName = name;
        this.attachmentType = type;
        this.attachmentSize = size;
    }

    /** Thu hoi: xoa noi dung that, giu dong de cac may khac nhan ra "da thu hoi". */
    public void recall() {
        this.deletedAt = Instant.now();
        this.content = "";
        this.attachmentName = null;
        this.attachmentType = null;
        this.attachmentSize = null;
    }

    public Long getId() { return id; }
    public Long getGroupId() { return groupId; }
    public Long getSenderUserId() { return senderUserId; }
    public String getSenderName() { return senderName; }
    public String getContent() { return content; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getDeletedAt() { return deletedAt; }
    public String getAttachmentName() { return attachmentName; }
    public String getAttachmentType() { return attachmentType; }
    public Integer getAttachmentSize() { return attachmentSize; }
    public boolean isDeleted() { return deletedAt != null; }
}
