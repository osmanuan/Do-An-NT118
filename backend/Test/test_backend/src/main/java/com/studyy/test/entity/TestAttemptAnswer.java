package com.studyy.test.entity;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(
        name = "test_attempt_answers",
        schema = "test",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uq_attempt_question_answer",
                        columnNames = {
                                "attempt_id",
                                "question_id"
                        }
                )
        }
)
public class TestAttemptAnswer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "attempt_id",
            nullable = false
    )
    private TestAttempt attempt;

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "question_id",
            nullable = false
    )
    private TestQuestion question;

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "selected_option_id",
            referencedColumnName = "id",
            nullable = false
    )
    private TestQuestionOption selectedOption;

    @Column(name = "is_correct")
    private Boolean correct;

    @Column(
            name = "answered_at",
            nullable = false
    )
    private Instant answeredAt;

    public TestAttemptAnswer() {
    }

    @PrePersist
    protected void onCreate() {
        if (this.answeredAt == null) {
            this.answeredAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public TestAttempt getAttempt() {
        return attempt;
    }

    public void setAttempt(TestAttempt attempt) {
        this.attempt = attempt;
    }

    public TestQuestion getQuestion() {
        return question;
    }

    public void setQuestion(TestQuestion question) {
        this.question = question;
    }

    public TestQuestionOption getSelectedOption() {
        return selectedOption;
    }

    public void setSelectedOption(
            TestQuestionOption selectedOption
    ) {
        this.selectedOption = selectedOption;
    }

    public Boolean getCorrect() {
        return correct;
    }

    public void setCorrect(Boolean correct) {
        this.correct = correct;
    }

    public Instant getAnsweredAt() {
        return answeredAt;
    }

    public void setAnsweredAt(Instant answeredAt) {
        this.answeredAt = answeredAt;
    }
}