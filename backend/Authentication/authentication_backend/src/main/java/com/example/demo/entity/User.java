package com.example.demo.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * So dien thoai dang nhap. NULL khi tai khoan duoc tao bang Google
     * va nguoi dung chua hoan tat buoc lien ket so dien thoai.
     */
    @Column(name = "phone_number", unique = true, length = 20)
    private String phoneNumber;

    /**
     * Dinh danh duy nhat cua tai khoan Google (claim "sub").
     * NULL voi tai khoan dang ky bang so dien thoai.
     */
    @Column(name = "google_sub", length = 255)
    private String googleSub;

    /**
     * Email Google da xac minh, hoac email nguoi dung nhap khi dang ky.
     * Tu v5 day la dinh danh dang nhap thu hai (unique, khong phan biet
     * hoa/thuong); xem database/schema.sql.
     */
    @Column(name = "email", length = 255)
    private String email;

    @Column(name = "avatar_url", length = 512)
    private String avatarUrl;

    /**
     * NULL voi tai khoan Google chua dat mat khau.
     * Tai khoan dang ky bang so dien thoai luon co mat khau.
     */
    @Column(name = "password_hash", length = 255)
    private String passwordHash;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 100)
    private String lastName;

    @Column(name = "phone_verified", nullable = false)
    private boolean phoneVerified = false;

    @Column(name = "totp_secret", length = 64)
    private String totpSecret;

    @Column(name = "totp_enabled", nullable = false)
    private boolean totpEnabled = false;

    @Column(name = "totp_confirmed_at")
    private OffsetDateTime totpConfirmedAt;

    @Column(name = "totp_last_used_step")
    private Long totpLastUsedStep;

    @Column(name = "totp_failed_attempts", nullable = false)
    private int totpFailedAttempts = 0;

    @Column(name = "totp_locked_until")
    private OffsetDateTime totpLockedUntil;

    /**
     * Khoa tai khoan boi quan tri vien. Tai khoan bi khoa khong the
     * dang nhap va khong the refresh token, nhung du lieu van duoc
     * giu lai (khac voi xoa tai khoan).
     */
    @Column(name = "is_locked", nullable = false)
    private boolean locked = false;

    @Column(name = "locked_at")
    private OffsetDateTime lockedAt;

    @Column(name = "locked_reason", length = 255)
    private String lockedReason;

    @Column(name = "created_at", nullable = false,
            updatable = false)
    private OffsetDateTime createdAt;

    public User() {
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = OffsetDateTime.now(ZoneOffset.UTC);
        }
    }

    public Long getId() {
        return id;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getGoogleSub() {
        return googleSub;
    }

    public void setGoogleSub(String googleSub) {
        this.googleSub = googleSub;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }

    /** Tai khoan Google chua lien ket so dien thoai. */
    public boolean needsPhoneLink() {
        return phoneNumber == null || phoneNumber.isBlank();
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public boolean isPhoneVerified() {
        return phoneVerified;
    }

    public void setPhoneVerified(boolean phoneVerified) {
        this.phoneVerified = phoneVerified;
    }

    public String getTotpSecret() {
        return totpSecret;
    }

    public void setTotpSecret(String totpSecret) {
        this.totpSecret = totpSecret;
    }

    public boolean isTotpEnabled() {
        return totpEnabled;
    }

    public void setTotpEnabled(boolean totpEnabled) {
        this.totpEnabled = totpEnabled;
    }

    public OffsetDateTime getTotpConfirmedAt() {
        return totpConfirmedAt;
    }

    public void setTotpConfirmedAt(OffsetDateTime totpConfirmedAt) {
        this.totpConfirmedAt = totpConfirmedAt;
    }

    public Long getTotpLastUsedStep() {
        return totpLastUsedStep;
    }

    public void setTotpLastUsedStep(Long totpLastUsedStep) {
        this.totpLastUsedStep = totpLastUsedStep;
    }

    public int getTotpFailedAttempts() {
        return totpFailedAttempts;
    }

    public void setTotpFailedAttempts(int totpFailedAttempts) {
        this.totpFailedAttempts = totpFailedAttempts;
    }

    public OffsetDateTime getTotpLockedUntil() {
        return totpLockedUntil;
    }

    public void setTotpLockedUntil(OffsetDateTime totpLockedUntil) {
        this.totpLockedUntil = totpLockedUntil;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public boolean isLocked() {
        return locked;
    }

    public void setLocked(boolean locked) {
        this.locked = locked;
    }

    public OffsetDateTime getLockedAt() {
        return lockedAt;
    }

    public void setLockedAt(OffsetDateTime lockedAt) {
        this.lockedAt = lockedAt;
    }

    public String getLockedReason() {
        return lockedReason;
    }

    public void setLockedReason(String lockedReason) {
        this.lockedReason = lockedReason;
    }
}
