package com.example.demo.repository;

import com.example.demo.entity.AuthSession;
import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface AuthSessionRepository
        extends JpaRepository<AuthSession, Long> {

    boolean existsByIdAndUser_IdAndRevokedAtIsNullAndExpiresAtAfter(
            Long sessionId,
            Long userId,
            OffsetDateTime now
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<AuthSession> findByRefreshTokenHash(String refreshTokenHash);

    @Modifying(flushAutomatically = true)
    @Query("""
    UPDATE AuthSession s
    SET s.revokedAt = :now
    WHERE s.user.id = :userId
      AND s.revokedAt IS NULL
    """)
    int revokeAllActiveSessionsForUser(
            @Param("userId") Long userId,
            @Param("now") OffsetDateTime now
    );

    @Modifying(flushAutomatically = true)
    @Query("""
    DELETE FROM AuthSession s
    WHERE s.user.id = :userId
    """)
    int deleteAllByUserId(@Param("userId") Long userId);

    // ------------------------------------------------------------------
    // Truy van cho trang quan tri (admin)
    // ------------------------------------------------------------------

    /** Tong so phien con hieu luc tren toan he thong. */
    long countByRevokedAtIsNullAndExpiresAtAfter(OffsetDateTime now);

    /** So phien con hieu luc cua mot nguoi dung. */
    long countByUserIdAndRevokedAtIsNullAndExpiresAtAfter(
            Long userId,
            OffsetDateTime now
    );

    /**
     * Lan dang nhap gan nhat cua tung nguoi dung (theo thoi diem tao
     * phien). Dung mot query duy nhat de tranh N+1 khi hien thi danh sach.
     *
     * Moi phan tu: [userId (Long), lastSessionAt (OffsetDateTime)]
     */
    @Query("""
    SELECT s.user.id, MAX(s.createdAt)
    FROM AuthSession s
    WHERE s.user.id IN :userIds
    GROUP BY s.user.id
    """)
    List<Object[]> findLastSessionAtByUserIds(
            @Param("userIds") Collection<Long> userIds
    );

    /**
     * So phien con hieu luc cua tung nguoi dung.
     *
     * Moi phan tu: [userId (Long), activeSessions (Long)]
     */
    @Query("""
    SELECT s.user.id, COUNT(s)
    FROM AuthSession s
    WHERE s.user.id IN :userIds
      AND s.revokedAt IS NULL
      AND s.expiresAt > :now
    GROUP BY s.user.id
    """)
    List<Object[]> countActiveSessionsByUserIds(
            @Param("userIds") Collection<Long> userIds,
            @Param("now") OffsetDateTime now
    );
}
