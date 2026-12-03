package com.studyy.flashcard.entity;

import com.studyy.flashcard.enums.FlashcardProgressStatus;
import jakarta.persistence.*;

import java.time.Instant;

/** Trạng thái ghi nhớ hiện tại của một thẻ với một người dùng (mỗi cặp một dòng). */
@Entity
@Table(name = "flashcard_progress", schema = "study")
public class FlashcardProgress {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "card_id", nullable = false)
    private Long cardId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 10)
    private FlashcardProgressStatus status;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public FlashcardProgress() {
    }

    @PrePersist
    @PreUpdate
    public void touch() {
        updatedAt = Instant.now();
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getCardId() {
        return cardId;
    }

    public void setCardId(Long cardId) {
        this.cardId = cardId;
    }

    public FlashcardProgressStatus getStatus() {
        return status;
    }

    public void setStatus(FlashcardProgressStatus status) {
        this.status = status;
    }
}
