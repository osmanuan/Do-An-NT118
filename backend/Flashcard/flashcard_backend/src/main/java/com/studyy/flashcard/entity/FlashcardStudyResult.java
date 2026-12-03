package com.studyy.flashcard.entity;

import jakarta.persistence.*;

import java.time.Instant;

/** Kết quả một lượt học bộ thẻ. */
@Entity
@Table(name = "flashcard_study_results", schema = "study")
public class FlashcardStudyResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "set_id", nullable = false)
    private Long setId;

    @Column(name = "mastered_count", nullable = false)
    private int masteredCount;

    @Column(name = "review_count", nullable = false)
    private int reviewCount;

    @Column(name = "duration_seconds", nullable = false)
    private long durationSeconds;

    /** Phiên học (study_sessions) tương ứng, nếu app có gửi kèm. */
    @Column(name = "study_session_id")
    private Long studySessionId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public FlashcardStudyResult() {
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

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getSetId() {
        return setId;
    }

    public void setSetId(Long setId) {
        this.setId = setId;
    }

    public int getMasteredCount() {
        return masteredCount;
    }

    public void setMasteredCount(int masteredCount) {
        this.masteredCount = masteredCount;
    }

    public int getReviewCount() {
        return reviewCount;
    }

    public void setReviewCount(int reviewCount) {
        this.reviewCount = reviewCount;
    }

    public long getDurationSeconds() {
        return durationSeconds;
    }

    public void setDurationSeconds(long durationSeconds) {
        this.durationSeconds = durationSeconds;
    }

    public Long getStudySessionId() {
        return studySessionId;
    }

    public void setStudySessionId(Long studySessionId) {
        this.studySessionId = studySessionId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
