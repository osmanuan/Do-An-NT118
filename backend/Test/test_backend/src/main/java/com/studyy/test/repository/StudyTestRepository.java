package com.studyy.test.repository;

import com.studyy.test.entity.StudyTest;
import com.studyy.test.enums.TestStatus;
import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface StudyTestRepository
        extends JpaRepository<StudyTest, Long> {

    Optional<StudyTest> findByIdAndDeletedAtIsNull(
            Long id
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT t
            FROM StudyTest t
            WHERE t.id = :testId
              AND t.deletedAt IS NULL
            """)
    Optional<StudyTest> findByIdAndDeletedAtIsNullForUpdate(
            @Param("testId") Long testId
    );

    Optional<StudyTest> findByCodeAndDeletedAtIsNull(
            String code
    );

    boolean existsByCode(
            String code
    );

    Page<StudyTest> findByOwnerUserIdAndDeletedAtIsNull(
            Long ownerUserId,
            Pageable pageable
    );

    Page<StudyTest> findByOwnerUserIdAndStatusAndDeletedAtIsNull(
            Long ownerUserId,
            TestStatus status,
            Pageable pageable
    );

    Page<StudyTest>
    findByStatusAndDeletedAtIsNullAndTitleContainingIgnoreCase(
            TestStatus status,
            String title,
            Pageable pageable
    );

    Optional<StudyTest>
    findByCodeAndStatusAndDeletedAtIsNull(
            String code,
            TestStatus status
    );
}