package com.studyy.study.entity;

import com.studyy.study.enums.GoalScope;
import com.studyy.study.enums.StudyActivityType;
import jakarta.persistence.*;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Mục tiêu học tập của một người dùng.
 *
 * <p>{@code DAILY} gắn với một ngày cụ thể, {@code WEEKLY} lặp theo thứ.
 * Tính duy nhất theo (user, ngày/thứ, loại) do index một phần ở DB đảm bảo,
 * vì cột ngày hoặc thứ có thể NULL nên ràng buộc UNIQUE thường không đủ.
 */
@Entity
@Table(name = "study_goals", schema = "study")
public class StudyGoal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "scope", nullable = false, length = 10)
    private GoalScope scope;

    @Column(name = "goal_date")
    private LocalDate goalDate;

    @Column(name = "weekday")
    private Integer weekday;

    @Enumerated(EnumType.STRING)
    @Column(name = "goal_type", nullable = false, length = 30)
    private StudyActivityType goalType;

    @Column(name = "target_seconds", nullable = false)
    private long targetSeconds;

    @Column(name = "target_count", nullable = false)
    private int targetCount;

    @Column(name = "repeat_in_day", nullable = false)
    private boolean repeatInDay;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public StudyGoal() {
    }

    @PrePersist
    public void prePersist() {
        Instant now = Instant.now();
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = Instant.now();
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

    public GoalScope getScope() {
        return scope;
    }

    public void setScope(GoalScope scope) {
        this.scope = scope;
    }

    public LocalDate getGoalDate() {
        return goalDate;
    }

    public void setGoalDate(LocalDate goalDate) {
        this.goalDate = goalDate;
    }

    public Integer getWeekday() {
        return weekday;
    }

    public void setWeekday(Integer weekday) {
        this.weekday = weekday;
    }

    public StudyActivityType getGoalType() {
        return goalType;
    }

    public void setGoalType(StudyActivityType goalType) {
        this.goalType = goalType;
    }

    public long getTargetSeconds() {
        return targetSeconds;
    }

    public void setTargetSeconds(long targetSeconds) {
        this.targetSeconds = targetSeconds;
    }

    public int getTargetCount() {
        return targetCount;
    }

    public void setTargetCount(int targetCount) {
        this.targetCount = targetCount;
    }

    public boolean isRepeatInDay() {
        return repeatInDay;
    }

    public void setRepeatInDay(boolean repeatInDay) {
        this.repeatInDay = repeatInDay;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
