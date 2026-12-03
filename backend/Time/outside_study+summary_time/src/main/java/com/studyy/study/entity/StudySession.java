package com.studyy.study.entity;

import com.studyy.study.enums.StudyActivityType;
import com.studyy.study.enums.StudyClosedReason;
import com.studyy.study.enums.StudySessionStatus;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(
        name = "study_sessions",
        schema = "study"
)
public class StudySession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Optimistic locking.
     *
     * <p>Truoc khi co truong nay, hai request dong thoi (double-tap, hoac app
     * retry khi mang chap chon) cung doc mot snapshot roi cung ghi, request
     * sau de len request truoc va lam mat thoi gian da cong.
     */
    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "activity_type", nullable = false, length = 30)
    private StudyActivityType activityType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private StudySessionStatus status;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "ended_at")
    private Instant endedAt;

    @Column(name = "total_active_seconds", nullable = false)
    private Long totalActiveSeconds;

    /**
     * Lan cuoi app con song va bao "toi van dang hoc".
     *
     * <p>Dung de chan truong hop app bi kill / het pin / mat mang: neu khong
     * co moc nay, luc nguoi dung mo lai app va bam ket thuc thi thoi gian
     * duoc tinh tu luc bat dau den luc bam — co the la hang chuc gio.
     */
    @Column(name = "last_heartbeat_at")
    private Instant lastHeartbeatAt;

    /** Duong nao da dong phien (MANUAL / LOGOUT / STALE). */
    @Enumerated(EnumType.STRING)
    @Column(name = "closed_reason", length = 20)
    private StudyClosedReason closedReason;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public StudySession() {
    }

    @PrePersist
    public void prePersist() {

        Instant now = Instant.now();

        if (startedAt == null) {
            startedAt = now;
        }

        if (createdAt == null) {
            createdAt = now;
        }

        updatedAt = now;

        if (status == null) {
            status = StudySessionStatus.WAITING;
        }

        if (totalActiveSeconds == null) {
            totalActiveSeconds = 0L;
        }
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = Instant.now();
    }

    /** True khi phien con hieu luc (chua ket thuc / chua huy). */
    public boolean isActive() {
        return status == StudySessionStatus.WAITING
                || status == StudySessionStatus.STUDYING
                || status == StudySessionStatus.PAUSED;
    }

    public Long getId() {
        return id;
    }

    public Long getVersion() {
        return version;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public StudyActivityType getActivityType() {
        return activityType;
    }

    public void setActivityType(StudyActivityType activityType) {
        this.activityType = activityType;
    }

    public StudySessionStatus getStatus() {
        return status;
    }

    public void setStatus(StudySessionStatus status) {
        this.status = status;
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

    public Long getTotalActiveSeconds() {
        return totalActiveSeconds;
    }

    public void setTotalActiveSeconds(Long totalActiveSeconds) {
        this.totalActiveSeconds = totalActiveSeconds;
    }

    public Instant getLastHeartbeatAt() {
        return lastHeartbeatAt;
    }

    public void setLastHeartbeatAt(Instant lastHeartbeatAt) {
        this.lastHeartbeatAt = lastHeartbeatAt;
    }

    public StudyClosedReason getClosedReason() {
        return closedReason;
    }

    public void setClosedReason(StudyClosedReason closedReason) {
        this.closedReason = closedReason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
