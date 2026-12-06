package com.studyy.group.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "study_groups")
public class StudyGroup {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 8)
    private String code;

    @Column(name = "owner_user_id", nullable = false)
    private Long ownerUserId;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 500)
    private String description = "";

    @Column(name = "max_members", nullable = false)
    private int maxMembers = 50;

    @Column(name = "password_hash", length = 100)
    private String passwordHash;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "deleted_at")
    private Instant deletedAt;

    protected StudyGroup() {
    }

    public StudyGroup(String code, Long ownerUserId, String name, String description,
                      int maxMembers, String passwordHash) {
        this.code = code;
        this.ownerUserId = ownerUserId;
        this.name = name;
        this.description = description;
        this.maxMembers = maxMembers;
        this.passwordHash = passwordHash;
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public Long getOwnerUserId() { return ownerUserId; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public int getMaxMembers() { return maxMembers; }
    public String getPasswordHash() { return passwordHash; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getDeletedAt() { return deletedAt; }
    public boolean hasPassword() { return passwordHash != null; }
    public void markDeleted() { this.deletedAt = Instant.now(); }
    public void changeOwner(Long newOwnerUserId) { this.ownerUserId = newOwnerUserId; }
}
