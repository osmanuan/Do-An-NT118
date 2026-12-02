package com.example.demo.service;

import com.example.demo.dto.admin.AdminActionResult;
import com.example.demo.dto.admin.AdminAuditEntry;
import com.example.demo.dto.admin.AdminDeleteUserRequest;
import com.example.demo.dto.admin.AdminStatsResponse;
import com.example.demo.dto.admin.AdminUserDetail;
import com.example.demo.dto.admin.AdminUserSummary;
import com.example.demo.dto.admin.PageResponse;

import com.example.demo.entity.AdminAuditLog;
import com.example.demo.entity.User;

import com.example.demo.exception.NotFoundException;

import com.example.demo.repository.AdminAuditLogRepository;
import com.example.demo.repository.AuthSessionRepository;
import com.example.demo.repository.PasskeyCredentialRepository;
import com.example.demo.repository.RecoveryCodeRepository;
import com.example.demo.repository.UserRepository;

import jakarta.persistence.criteria.Predicate;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Nghiep vu cua trang quan tri: thong ke, tim kiem nguoi dung,
 * khoa / mo khoa, thu hoi phien, dat lai TOTP, xoa tai khoan.
 *
 * Moi thao tac thay doi trang thai deu ghi vao admin_audit_log.
 */
@Service
public class AdminUserService {

    public static final String ACTION_LOCK = "USER_LOCKED";
    public static final String ACTION_UNLOCK = "USER_UNLOCKED";
    public static final String ACTION_REVOKE_SESSIONS = "SESSIONS_REVOKED";
    public static final String ACTION_RESET_TOTP = "TOTP_RESET";
    public static final String ACTION_DELETE = "USER_DELETED";

    private final UserRepository userRepository;
    private final AuthSessionRepository authSessionRepository;
    private final RecoveryCodeRepository recoveryCodeRepository;
    private final PasskeyCredentialRepository passkeyCredentialRepository;
    private final AdminAuditLogRepository auditLogRepository;

    public AdminUserService(
            UserRepository userRepository,
            AuthSessionRepository authSessionRepository,
            RecoveryCodeRepository recoveryCodeRepository,
            PasskeyCredentialRepository passkeyCredentialRepository,
            AdminAuditLogRepository auditLogRepository
    ) {
        this.userRepository = userRepository;
        this.authSessionRepository = authSessionRepository;
        this.recoveryCodeRepository = recoveryCodeRepository;
        this.passkeyCredentialRepository = passkeyCredentialRepository;
        this.auditLogRepository = auditLogRepository;
    }

    // ==================================================================
    // Thong ke
    // ==================================================================

    @Transactional(readOnly = true)
    public AdminStatsResponse stats() {

        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

        long total = userRepository.count();

        return new AdminStatsResponse(
                total,
                userRepository.countByPhoneVerifiedTrue(),
                userRepository.countByPhoneVerifiedFalse(),
                userRepository.countByLockedTrue(),
                userRepository.countByTotpEnabledTrue(),
                authSessionRepository
                        .countByRevokedAtIsNullAndExpiresAtAfter(now),
                userRepository.countByCreatedAtAfter(now.minusDays(7)),
                userRepository.countByCreatedAtAfter(now.minusDays(30))
        );
    }

    // ==================================================================
    // Danh sach nguoi dung
    // ==================================================================

    @Transactional(readOnly = true)
    public PageResponse<AdminUserSummary> listUsers(
            String keyword,
            String status,
            int page,
            int size,
            String sort
    ) {

        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                clampSize(size),
                resolveSort(sort)
        );

        List<Specification<User>> specs = new ArrayList<>();

        if (keyword != null && !keyword.isBlank()) {

            String like = "%"
                    + keyword.trim().toLowerCase(Locale.ROOT)
                    + "%";

            specs.add((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("phoneNumber")), like),
                    cb.like(cb.lower(root.get("firstName")), like),
                    cb.like(cb.lower(root.get("lastName")), like),
                    cb.like(cb.lower(root.get("email")), like)
            ));
        }

        String normalizedStatus = status == null
                ? "all"
                : status.trim().toLowerCase(Locale.ROOT);

        switch (normalizedStatus) {
            case "verified" -> specs.add(
                    (root, query, cb) -> cb.isTrue(root.get("phoneVerified"))
            );
            case "unverified" -> specs.add(
                    (root, query, cb) -> cb.isFalse(root.get("phoneVerified"))
            );
            case "locked" -> specs.add(
                    (root, query, cb) -> cb.isTrue(root.get("locked"))
            );
            case "totp" -> specs.add(
                    (root, query, cb) -> cb.isTrue(root.get("totpEnabled"))
            );
            default -> {
                // "all" - khong them dieu kien
            }
        }

        Specification<User> specification = null;

        for (Specification<User> spec : specs) {
            specification = specification == null
                    ? spec
                    : specification.and(spec);
        }

        Page<User> users = userRepository.findAll(specification, pageable);

        List<Long> ids = users.getContent().stream()
                .map(User::getId)
                .toList();

        Map<Long, OffsetDateTime> lastLoginByUser = new HashMap<>();
        Map<Long, Long> activeSessionsByUser = new HashMap<>();

        if (!ids.isEmpty()) {

            for (Object[] row : authSessionRepository
                    .findLastSessionAtByUserIds(ids)) {

                lastLoginByUser.put(
                        (Long) row[0],
                        (OffsetDateTime) row[1]
                );
            }

            OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

            for (Object[] row : authSessionRepository
                    .countActiveSessionsByUserIds(ids, now)) {

                activeSessionsByUser.put(
                        (Long) row[0],
                        ((Number) row[1]).longValue()
                );
            }
        }

        return PageResponse.of(
                users,
                user -> toSummary(
                        user,
                        lastLoginByUser,
                        activeSessionsByUser
                )
        );
    }

    // ==================================================================
    // Chi tiet mot nguoi dung
    // ==================================================================

    @Transactional(readOnly = true)
    public AdminUserDetail getUser(Long userId) {

        User user = requireUser(userId);

        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

        long activeSessions = authSessionRepository
                .countByUserIdAndRevokedAtIsNullAndExpiresAtAfter(
                        userId,
                        now
                );

        OffsetDateTime lastLoginAt = authSessionRepository
                .findLastSessionAtByUserIds(List.of(userId))
                .stream()
                .findFirst()
                .map(row -> (OffsetDateTime) row[1])
                .orElse(null);

        long recoveryCodesLeft = recoveryCodeRepository
                .countByUser_IdAndUsedAtIsNull(userId);

        long auditEntries = auditLogRepository
                .countByTargetUserId(userId);

        return new AdminUserDetail(
                user.getId(),
                user.getPhoneNumber(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                fullName(user),
                user.isPhoneVerified(),
                user.isTotpEnabled(),
                user.getGoogleSub() != null,
                user.getTotpConfirmedAt(),
                user.isLocked(),
                user.getLockedAt(),
                user.getLockedReason(),
                user.getCreatedAt(),
                lastLoginAt,
                activeSessions,
                recoveryCodesLeft,
                auditEntries
        );
    }

    // ==================================================================
    // Thao tac
    // ==================================================================

    @Transactional
    public AdminActionResult lockUser(
            Long userId,
            String reason,
            String adminUsername
    ) {

        User user = requireLockedUser(userId);

        if (user.isLocked()) {
            return new AdminActionResult(
                    "Tài khoản vốn đã bị khóa",
                    user.getId(),
                    ACTION_LOCK
            );
        }

        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

        user.setLocked(true);
        user.setLockedAt(now);
        user.setLockedReason(
                reason == null || reason.isBlank()
                        ? "Khóa bởi quản trị viên"
                        : reason.trim()
        );

        // Dang xuat ngay lap tuc tren moi thiet bi
        authSessionRepository.revokeAllActiveSessionsForUser(
                userId,
                now
        );

        audit(
                adminUsername,
                ACTION_LOCK,
                user,
                user.getLockedReason()
        );

        return new AdminActionResult(
                "Đã khóa tài khoản " + displayName(user),
                user.getId(),
                ACTION_LOCK
        );
    }

    @Transactional
    public AdminActionResult unlockUser(
            Long userId,
            String adminUsername
    ) {

        User user = requireLockedUser(userId);

        if (!user.isLocked()) {
            return new AdminActionResult(
                    "Tài khoản đang không bị khóa",
                    user.getId(),
                    ACTION_UNLOCK
            );
        }

        String previousReason = user.getLockedReason();

        user.setLocked(false);
        user.setLockedAt(null);
        user.setLockedReason(null);

        audit(
                adminUsername,
                ACTION_UNLOCK,
                user,
                previousReason == null
                        ? null
                        : "Trước đó: " + previousReason
        );

        return new AdminActionResult(
                "Đã mở khóa tài khoản " + displayName(user),
                user.getId(),
                ACTION_UNLOCK
        );
    }

    @Transactional
    public AdminActionResult revokeSessions(
            Long userId,
            String adminUsername
    ) {

        User user = requireLockedUser(userId);

        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

        int revoked = authSessionRepository
                .revokeAllActiveSessionsForUser(userId, now);

        audit(
                adminUsername,
                ACTION_REVOKE_SESSIONS,
                user,
                "Thu hồi " + revoked + " phiên đăng nhập"
        );

        return new AdminActionResult(
                "Đã thu hồi " + revoked + " phiên đăng nhập",
                user.getId(),
                ACTION_REVOKE_SESSIONS
        );
    }

    @Transactional
    public AdminActionResult resetTotp(
            Long userId,
            String adminUsername
    ) {

        User user = requireLockedUser(userId);

        boolean hadTotp = user.isTotpEnabled()
                || (user.getTotpSecret() != null
                && !user.getTotpSecret().isBlank());

        if (!hadTotp) {
            return new AdminActionResult(
                    "Tài khoản chưa thiết lập TOTP",
                    user.getId(),
                    ACTION_RESET_TOTP
            );
        }

        user.setTotpEnabled(false);
        user.setTotpSecret(null);
        user.setTotpConfirmedAt(null);
        user.setTotpLastUsedStep(null);
        user.setTotpFailedAttempts(0);
        user.setTotpLockedUntil(null);

        // Ma khoi phuc gan voi secret cu nen phai xoa
        recoveryCodeRepository.deleteAllByUser_Id(userId);

        audit(
                adminUsername,
                ACTION_RESET_TOTP,
                user,
                "Người dùng phải thiết lập lại TOTP"
        );

        return new AdminActionResult(
                "Đã đặt lại TOTP. Người dùng cần thiết lập lại trên ứng dụng.",
                user.getId(),
                ACTION_RESET_TOTP
        );
    }

    @Transactional
    public AdminActionResult deleteUser(
            Long userId,
            AdminDeleteUserRequest request,
            String adminUsername
    ) {

        User user = requireLockedUser(userId);

        // Tai khoan Google chua lien ket so dien thoai khong co gi de
        // go ra de xac nhan, nen dung email lam gia tri doi chieu.
        String expected = user.getPhoneNumber() != null
                ? user.getPhoneNumber()
                : user.getEmail();

        if (expected == null
                || !expected.equals(request.confirmPhoneNumber().trim())) {

            throw new IllegalArgumentException(
                    "Thông tin xác nhận không khớp"
            );
        }

        // Ghi log truoc khi xoa de con thong tin
        audit(
                adminUsername,
                ACTION_DELETE,
                user,
                "Xóa vĩnh viễn tài khoản"
        );

        // Luu log truoc, sau do moi xoa du lieu lien quan
        auditLogRepository.flush();

        authSessionRepository.deleteAllByUserId(userId);
        recoveryCodeRepository.deleteAllByUser_Id(userId);
        passkeyCredentialRepository.deleteAllByUser_Id(userId);

        String phone = displayName(user);

        userRepository.delete(user);
        userRepository.flush();

        return new AdminActionResult(
                "Đã xóa vĩnh viễn tài khoản " + phone,
                userId,
                ACTION_DELETE
        );
    }

    // ==================================================================
    // Nhat ky thao tac
    // ==================================================================

    @Transactional(readOnly = true)
    public PageResponse<AdminAuditEntry> listAuditLog(
            int page,
            int size
    ) {

        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                clampSize(size)
        );

        Page<AdminAuditLog> logs =
                auditLogRepository.findAllByOrderByCreatedAtDesc(pageable);

        return PageResponse.of(logs, AdminUserService::toAuditEntry);
    }

    // ==================================================================
    // Tien ich
    // ==================================================================

    private User requireUser(Long userId) {
        return userRepository.findById(userId).orElseThrow(() ->
                new NotFoundException("Không tìm thấy người dùng")
        );
    }

    /** Lay user va khoa dong de tranh 2 quan tri vien sua cung luc. */
    private User requireLockedUser(Long userId) {
        return userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new NotFoundException(
                        "Không tìm thấy người dùng"
                ));
    }

    private void audit(
            String adminUsername,
            String action,
            User target,
            String detail
    ) {
        auditLogRepository.save(new AdminAuditLog(
                adminUsername == null ? "unknown" : adminUsername,
                action,
                target.getId(),
                displayName(target),
                truncate(detail, 500)
        ));
    }

    private static String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max
                ? value
                : value.substring(0, max);
    }

    private AdminUserSummary toSummary(
            User user,
            Map<Long, OffsetDateTime> lastLoginByUser,
            Map<Long, Long> activeSessionsByUser
    ) {
        return new AdminUserSummary(
                user.getId(),
                user.getPhoneNumber(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                fullName(user),
                user.isPhoneVerified(),
                user.isTotpEnabled(),
                user.getGoogleSub() != null,
                user.isLocked(),
                user.getCreatedAt(),
                lastLoginByUser.get(user.getId()),
                activeSessionsByUser.getOrDefault(user.getId(), 0L)
        );
    }

    static String fullName(User user) {
        String name = (user.getLastName() == null ? "" : user.getLastName())
                + " "
                + (user.getFirstName() == null ? "" : user.getFirstName());
        return name.trim();
    }

    /**
     * Nhan hien thi cho thong bao: uu tien so dien thoai, sau do email
     * (tai khoan Google chua lien ket), cuoi cung la #id.
     */
    static String displayName(User user) {

        if (user.getPhoneNumber() != null && !user.getPhoneNumber().isBlank()) {
            return user.getPhoneNumber();
        }

        if (user.getEmail() != null && !user.getEmail().isBlank()) {
            return user.getEmail();
        }

        return "#" + user.getId();
    }

    private static int clampSize(int size) {
        if (size < 1) {
            return 20;
        }
        return Math.min(size, 100);
    }

    private static Sort resolveSort(String sort) {

        if (sort == null || sort.isBlank()) {
            return Sort.by(Sort.Direction.DESC, "createdAt");
        }

        String[] parts = sort.split(",");
        String field = parts[0].trim();
        String direction = parts.length > 1 ? parts[1].trim() : "desc";

        Sort.Direction dir = "asc".equalsIgnoreCase(direction)
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;

        return switch (field) {
            case "phoneNumber", "email", "lastName", "createdAt", "id" ->
                    Sort.by(dir, field);
            case "name" -> Sort.by(dir, "lastName")
                    .and(Sort.by(dir, "firstName"));
            default -> Sort.by(Sort.Direction.DESC, "createdAt");
        };
    }

    private static AdminAuditEntry toAuditEntry(AdminAuditLog log) {
        return new AdminAuditEntry(
                log.getId(),
                log.getAdminUsername(),
                log.getAction(),
                actionLabel(log.getAction()),
                log.getTargetUserId(),
                log.getTargetPhone(),
                log.getDetail(),
                log.getCreatedAt()
        );
    }

    private static String actionLabel(String action) {
        if (action == null) {
            return "";
        }
        return switch (action) {
            case ACTION_LOCK -> "Khóa tài khoản";
            case ACTION_UNLOCK -> "Mở khóa tài khoản";
            case ACTION_REVOKE_SESSIONS -> "Thu hồi phiên đăng nhập";
            case ACTION_RESET_TOTP -> "Đặt lại TOTP";
            case ACTION_DELETE -> "Xóa tài khoản";
            default -> action;
        };
    }
}
