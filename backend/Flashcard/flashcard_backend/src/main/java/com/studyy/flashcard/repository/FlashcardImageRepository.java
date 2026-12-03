package com.studyy.flashcard.repository;

import com.studyy.flashcard.entity.FlashcardImage;
import com.studyy.flashcard.enums.FlashcardImageSide;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface FlashcardImageRepository extends JpaRepository<FlashcardImage, Long> {

    Optional<FlashcardImage> findByCardIdAndSide(Long cardId, FlashcardImageSide side);

    /** Mỗi dòng là {@code [cardId, side]}; không đọc nội dung ảnh. */
    @Query("select i.cardId, i.side from FlashcardImage i where i.cardId in :ids")
    List<Object[]> findSidesByCardIds(@Param("ids") Collection<Long> ids);

    @Modifying(flushAutomatically = true)
    @Query("delete from FlashcardImage i where i.cardId = :cardId")
    void removeForCard(@Param("cardId") Long cardId);

    @Modifying(flushAutomatically = true)
    @Query("""
            delete from FlashcardImage i
             where i.cardId in (select c.id from Flashcard c where c.setId = :setId)
            """)
    void removeForSet(@Param("setId") Long setId);
}
