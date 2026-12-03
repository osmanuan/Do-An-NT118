package com.studyy.flashcard.repository;

import com.studyy.flashcard.entity.Flashcard;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface FlashcardRepository extends JpaRepository<Flashcard, Long> {

    List<Flashcard> findBySetIdOrderByPositionAscIdAsc(Long setId);

    long countBySetId(Long setId);

    /** Mỗi dòng là {@code [setId, số thẻ]}. */
    @Query("""
            select c.setId, count(c) from Flashcard c
             where c.setId in :ids group by c.setId
            """)
    List<Object[]> countBySetIds(@Param("ids") Collection<Long> ids);

    /** Vị trí lớn nhất trong bộ, -1 khi bộ chưa có thẻ. */
    @Query("select coalesce(max(c.position), -1) from Flashcard c where c.setId = :setId")
    int maxPosition(@Param("setId") Long setId);

    @Query("select c.id from Flashcard c where c.setId = :setId")
    List<Long> findIdsBySetId(@Param("setId") Long setId);

    @Modifying(flushAutomatically = true)
    @Query("delete from Flashcard c where c.setId = :setId")
    void removeAllInSet(@Param("setId") Long setId);
}
