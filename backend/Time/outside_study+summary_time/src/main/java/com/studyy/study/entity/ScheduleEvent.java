package com.studyy.study.entity;

import com.studyy.study.enums.ScheduleRecurrence;
import com.studyy.study.enums.ScheduleSource;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/**
 * Sự kiện lịch của một người dùng.
 *
 * <p>{@code id} do client sinh (UUID) để PUT lặp lại là idempotent khi mạng
 * chập chờn. Sự kiện đọc từ lịch thiết bị có {@code source = DEVICE} và
 * {@code externalId} là id trong CalendarProvider. Xoá là xoá mềm để lần đồng
 * bộ sau biết mà gỡ.
 */
@Entity
@Table(name = "schedule_events", schema = "study")
public class ScheduleEvent {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "note", length = 2000)
    private String note;

    @Column(name = "start_at", nullable = false)
    private Instant startAt;

    @Column(name = "end_at", nullable = false)
    private Instant endAt;

    @Column(name = "color_key", nullable = false)
    private int colorKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "recurrence", nullable = false, length = 10)
    private ScheduleRecurrence recurrence = ScheduleRecurrence.NONE;

    /** Danh sách thứ dạng "1,3,5"; rỗng khi không phải CUSTOM. */
    @Column(name = "weekdays", nullable = false, length = 20)
    private String weekdays = "";

    /** Các ngày cụ thể dạng "2026-11-20,2026-11-22"; rỗng khi không dùng. */
    @Column(name = "custom_dates", nullable = false, columnDefinition = "TEXT")
    private String customDates = "";

    @Column(name = "reminder_minutes")
    private Integer reminderMinutes;

    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false, length = 10)
    private ScheduleSource source = ScheduleSource.APP;

    @Column(name = "external_id", length = 128)
    private String externalId;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public ScheduleEvent() {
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

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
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

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public Instant getStartAt() {
        return startAt;
    }

    public void setStartAt(Instant startAt) {
        this.startAt = startAt;
    }

    public Instant getEndAt() {
        return endAt;
    }

    public void setEndAt(Instant endAt) {
        this.endAt = endAt;
    }

    public int getColorKey() {
        return colorKey;
    }

    public void setColorKey(int colorKey) {
        this.colorKey = colorKey;
    }

    public ScheduleRecurrence getRecurrence() {
        return recurrence;
    }

    public void setRecurrence(ScheduleRecurrence recurrence) {
        this.recurrence = recurrence;
    }

    public String getWeekdays() {
        return weekdays;
    }

    public void setWeekdays(String weekdays) {
        this.weekdays = weekdays;
    }

    public String getCustomDates() {
        return customDates == null ? "" : customDates;
    }

    public void setCustomDates(String customDates) {
        this.customDates = customDates == null ? "" : customDates;
    }

    public Integer getReminderMinutes() {
        return reminderMinutes;
    }

    public void setReminderMinutes(Integer reminderMinutes) {
        this.reminderMinutes = reminderMinutes;
    }

    public ScheduleSource getSource() {
        return source;
    }

    public void setSource(ScheduleSource source) {
        this.source = source;
    }

    public String getExternalId() {
        return externalId;
    }

    public void setExternalId(String externalId) {
        this.externalId = externalId;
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
}
