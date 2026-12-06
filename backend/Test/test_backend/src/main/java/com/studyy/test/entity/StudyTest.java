package com.studyy.test.entity;

import com.studyy.test.enums.TestStatus;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(
        name = "tests",
        schema = "test"
)
public class StudyTest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
            name = "owner_user_id",
            nullable = false
    )
    private Long ownerUserId;

    @Column(
            name = "code",
            nullable = false,
            unique = true,
            length = 16
    )
    private String code;

    @Column(
            name = "title",
            nullable = false,
            length = 200
    )
    private String title;

    @Column(
            name = "description",
            nullable = false,
            length = 2000
    )
    private String description;

    @Column(
            name = "duration_seconds",
            nullable = false
    )
    private Integer durationSeconds;

    @Column(
            name = "question_count",
            nullable = false
    )
    private Integer questionCount = 0;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "status",
            nullable = false,
            length = 20
    )
    private TestStatus status = TestStatus.DRAFT;

    @Column(
            name = "shuffle_questions",
            nullable = false
    )
    private Boolean shuffleQuestions = false;

    @Column(
            name = "shuffle_answers",
            nullable = false
    )
    private Boolean shuffleAnswers = false;

    @Column(
            name = "show_results",
            nullable = false
    )
    private Boolean showResults = true;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private Instant createdAt;

    @Column(
            name = "updated_at",
            nullable = false
    )
    private Instant updatedAt;

    @Version
    @Column(
            name = "version",
            nullable = false
    )
    private Long version;

    public StudyTest() {
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();

        this.createdAt = now;
        this.updatedAt = now;

        if (this.questionCount == null) {
            this.questionCount = 0;
        }

        if (this.status == null) {
            this.status = TestStatus.DRAFT;
        }

        if (this.shuffleQuestions == null) {
            this.shuffleQuestions = false;
        }

        if (this.shuffleAnswers == null) {
            this.shuffleAnswers = false;
        }

        if (this.showResults == null) {
            this.showResults = true;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Long getOwnerUserId() {
        return ownerUserId;
    }

    public void setOwnerUserId(Long ownerUserId) {
        this.ownerUserId = ownerUserId;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getDurationSeconds() {
        return durationSeconds;
    }

    public void setDurationSeconds(Integer durationSeconds) {
        this.durationSeconds = durationSeconds;
    }

    public Integer getQuestionCount() {
        return questionCount;
    }

    public void setQuestionCount(Integer questionCount) {
        this.questionCount = questionCount;
    }

    public TestStatus getStatus() {
        return status;
    }

    public void setStatus(TestStatus status) {
        this.status = status;
    }

    public boolean isShuffleQuestions() {
        return Boolean.TRUE.equals(shuffleQuestions);
    }

    public void setShuffleQuestions(Boolean shuffleQuestions) {
        this.shuffleQuestions = shuffleQuestions;
    }

    public boolean isShuffleAnswers() {
        return Boolean.TRUE.equals(shuffleAnswers);
    }

    public void setShuffleAnswers(Boolean shuffleAnswers) {
        this.shuffleAnswers = shuffleAnswers;
    }

    public boolean isShowResults() {
        return !Boolean.FALSE.equals(showResults);
    }

    public void setShowResults(Boolean showResults) {
        this.showResults = showResults;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public void setPublishedAt(Instant publishedAt) {
        this.publishedAt = publishedAt;
    }

    public Instant getDeletedAt() {
        return deletedAt;
    }

    public void setDeletedAt(Instant deletedAt) {
        this.deletedAt = deletedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Long getVersion() {
        return version;
    }
}