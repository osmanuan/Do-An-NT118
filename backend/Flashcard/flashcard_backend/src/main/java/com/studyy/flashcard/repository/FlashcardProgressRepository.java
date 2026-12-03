package com.studyy.flashcard.repository;

import com.studyy.flashcard.entity.FlashcardProgress;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface FlashcardProgressRepository extends JpaRepository<FlashcardProgress, Long> {

    List<FlashcardProgress> findByUserIdAndCardIdIn(Long userId, Collection<Long> cardIds);

    /** Mỗi dòng là {@code [status, số thẻ]}, chỉ tính thẻ còn trong bộ. */
    @Query("""
            select p.status, count(p) from FlashcardProgress p
             where p.userId = :userId
               and p.cardId in (select c.id from Flashcard c where c.setId = :setId)
             group by p.status
            """)
    List<Object[]> countByStatus(@Param("userId") Long userId, @Param("setId") Long setId);

    @Modifying(flushAutomatically = true)
    @Query("delete from FlashcardProgress p where p.cardId = :cardId")
    void removeForCard(@Param("cardId") Long cardId);

    @Modifying(flushAutomatically = true)
    @Query("""
            delete from FlashcardProgress p
             where p.cardId in (select c.id from Flashcard c where c.setId = :setId)
            """)
    void removeForSet(@Param("setId") Long setId);
}
