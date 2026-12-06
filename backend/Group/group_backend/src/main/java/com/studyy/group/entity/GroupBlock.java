package com.studyy.group.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "group_blocks")
public class GroupBlock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "group_id", nullable = false)
    private Long groupId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "user_name", nullable = false, length = 100)
    private String userName;

    @Column(name = "blocked_at", nullable = false)
    private Instant blockedAt = Instant.now();

    protected GroupBlock() {
    }

    public GroupBlock(Long groupId, Long userId, String userName) {
        this.groupId = groupId;
        this.userId = userId;
        this.userName = userName;
    }

    public Long getId() { return id; }
    public Long getGroupId() { return groupId; }
    public Long getUserId() { return userId; }
    public String getUserName() { return userName; }
    public Instant getBlockedAt() { return blockedAt; }
}
