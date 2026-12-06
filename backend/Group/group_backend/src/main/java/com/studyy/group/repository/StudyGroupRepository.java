package com.studyy.group.repository;

import com.studyy.group.entity.StudyGroup;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudyGroupRepository extends JpaRepository<StudyGroup, Long> {

    Optional<StudyGroup> findByIdAndDeletedAtIsNull(Long id);

    Optional<StudyGroup> findByCodeAndDeletedAtIsNull(String code);

    boolean existsByCode(String code);

    List<StudyGroup> findTop200ByDeletedAtIsNullOrderByIdDesc();
}
