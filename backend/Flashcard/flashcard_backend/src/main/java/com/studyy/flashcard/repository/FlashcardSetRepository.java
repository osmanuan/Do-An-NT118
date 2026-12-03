package com.studyy.flashcard.repository;

import com.studyy.flashcard.entity.FlashcardSet;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

import java.util.Optional;

public interface FlashcardSetRepository extends JpaRepository<FlashcardSet, Long> {

    Optional<FlashcardSet> findByIdAndUserId(Long id, Long userId);

    long countByUserId(Long userId);

    /** Khoá dòng bộ để hai lần thêm thẻ song song không cùng vượt giới hạn. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from FlashcardSet s where s.id = :id and s.userId = :userId")
    Optional<FlashcardSet> lockByIdAndUserId(@Param("id") Long id, @Param("userId") Long userId);

    /**
     * Tìm trong bộ của chính user. {@code pattern} đã ở dạng chữ thường và đã
     * escape bằng {@code !} cho {@code %} và {@code _}.
     */
    @Query("""
            select s from FlashcardSet s
             where s.userId = :userId
               and (lower(s.name) like :pattern escape '!'
                    or lower(coalesce(s.description, '')) like :pattern escape '!')
            """)
    Page<FlashcardSet> searchMine(
            @Param("userId") Long userId,
            @Param("pattern") String pattern,
            Pageable pageable
    );

    /** Bộ của user cộng với mọi bộ PUBLIC. */
    @Query("""
            select s from FlashcardSet s
             where (s.userId = :userId
                    or s.visibility = com.studyy.flashcard.enums.FlashcardVisibility.PUBLIC)
               and (lower(s.name) like :pattern escape '!'
                    or lower(coalesce(s.description, '')) like :pattern escape '!')
            """)
    Page<FlashcardSet> searchAll(
            @Param("userId") Long userId,
            @Param("pattern") String pattern,
            Pageable pageable
    );

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update FlashcardSet s set s.folderId = null
             where s.folderId = :folderId and s.userId = :userId
            """)
    int clearFolder(@Param("folderId") Long folderId, @Param("userId") Long userId);
}
