package com.studyy.group.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Noi dung file dinh kem cua mot tin nhan (tach bang de danh sach tin khong doc file). */
@Entity
@Table(name = "group_message_files")
public class GroupMessageFile {

    @Id
    @Column(name = "message_id")
    private Long messageId;

    @JdbcTypeCode(SqlTypes.VARBINARY)
    @Column(name = "data", nullable = false)
    private byte[] data;

    protected GroupMessageFile() {
    }

    public GroupMessageFile(Long messageId, byte[] data) {
        this.messageId = messageId;
        this.data = data;
    }

    public Long getMessageId() { return messageId; }
    public byte[] getData() { return data; }
}
