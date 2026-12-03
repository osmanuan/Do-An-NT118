package com.studyy.study.entity;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(
        name = "study_session_segments",
        schema = "study"
)
public class StudySessionSegment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private StudySession session;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "ended_at")
    private Instant endedAt;

    /**
     * Do dai doan hoc, tinh bang giay, lam tron den giay gan nhat.
     *
     * <p>Su dung {@code Math.round} thay vi {@code Duration.getSeconds()}
     * (cat cut): mot buoi hoc pause/resume nhieu lan se bi tru dan ~1 giay
     * moi lan.
     */
    @Column(name = "duration_seconds")
    private Long durationSeconds;

    @Column(name = "close_reason", length = 20)
    private String closeReason;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public StudySessionSegment() {
    }

    @PrePersist
    public void prePersist() {

        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public Long getVersion() {
        return version;
    }

    public StudySession getSession() {
        return session;
    }

    public void setSession(StudySession session) {
        this.session = session;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(Instant startedAt) {
        this.startedAt = startedAt;
    }

    public Instant getEndedAt() {
        return endedAt;
    }

    public void setEndedAt(Instant endedAt) {
        this.endedAt = endedAt;
    }

    public Long getDurationSeconds() {
        return durationSeconds;
    }

    public void setDurationSeconds(Long durationSeconds) {
        this.durationSeconds = durationSeconds;
    }

    public String getCloseReason() {
        return closeReason;
    }

    public void setCloseReason(String closeReason) {
        this.closeReason = closeReason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
