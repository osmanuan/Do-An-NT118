package com.studyy.flashcard.repository;

import com.studyy.flashcard.entity.FlashcardStudyResult;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface FlashcardStudyResultRepository extends JpaRepository<FlashcardStudyResult, Long> {

    long countByUserIdAndSetId(Long userId, Long setId);

    @Query("""
            select coalesce(sum(r.durationSeconds), 0L) from FlashcardStudyResult r
             where r.userId = :userId and r.setId = :setId
            """)
    long totalDuration(@Param("userId") Long userId, @Param("setId") Long setId);

    Optional<FlashcardStudyResult> findFirstByUserIdAndSetIdOrderByCreatedAtDescIdDesc(
            Long userId, Long setId);

    @Modifying(flushAutomatically = true)
    @Query("delete from FlashcardStudyResult r where r.setId = :setId")
    void removeForSet(@Param("setId") Long setId);
}
