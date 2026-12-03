package com.studyy.flashcard.entity;

import com.studyy.flashcard.enums.FlashcardImageSide;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

/** Ảnh minh hoạ một mặt của thẻ (mỗi cặp thẻ và mặt có tối đa một ảnh). */
@Entity
@Table(name = "flashcard_images", schema = "study")
public class FlashcardImage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "card_id", nullable = false)
    private Long cardId;

    @Enumerated(EnumType.STRING)
    @Column(name = "side", nullable = false, length = 5)
    private FlashcardImageSide side;

    @Column(name = "content_type", nullable = false, length = 30)
    private String contentType;

    @JdbcTypeCode(SqlTypes.VARBINARY)
    @Column(name = "data", nullable = false)
    private byte[] data;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public FlashcardImage() {
    }

    @PrePersist
    @PreUpdate
    public void touch() {
        updatedAt = Instant.now();
    }

    public Long getCardId() {
        return cardId;
    }

    public void setCardId(Long cardId) {
        this.cardId = cardId;
    }

    public FlashcardImageSide getSide() {
        return side;
    }

    public void setSide(FlashcardImageSide side) {
        this.side = side;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public byte[] getData() {
        return data;
    }

    public void setData(byte[] data) {
        this.data = data;
    }
}
