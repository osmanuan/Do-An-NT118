package com.studyy.flashcard.repository;

import com.studyy.flashcard.entity.FlashcardFolder;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FlashcardFolderRepository extends JpaRepository<FlashcardFolder, Long> {

    Optional<FlashcardFolder> findByIdAndUserId(Long id, Long userId);

    long countByUserId(Long userId);

    List<FlashcardFolder> findByUserIdOrderByCreatedAtAscIdAsc(Long userId);
}
