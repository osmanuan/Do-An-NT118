package com.studyy.test.repository;

import com.studyy.test.entity.TestAttempt;
import com.studyy.test.enums.TestAttemptStatus;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TestAttemptRepository
        extends JpaRepository<TestAttempt, Long> {

    Optional<TestAttempt> findByIdAndUserId(
            Long attemptId,
            Long userId
    );

    Optional<TestAttempt>
    findByTest_IdAndUserIdAndStatus(
            Long testId,
            Long userId,
            TestAttemptStatus status
    );

    Optional<TestAttempt>
    findTopByTest_IdAndUserIdOrderByAttemptNoDesc(
            Long testId,
            Long userId
    );

    Page<TestAttempt>
    findByUserIdOrderByStartedAtDesc(
            Long userId,
            Pageable pageable
    );

    Page<TestAttempt> findByUserIdAndStatusOrderBySubmittedAtDesc(
            Long userId,
            TestAttemptStatus status,
            Pageable pageable
    );

    boolean existsByTest_Id(
            Long testId
    );
}
