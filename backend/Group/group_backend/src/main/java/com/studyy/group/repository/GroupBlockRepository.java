package com.studyy.group.repository;

import com.studyy.group.entity.GroupBlock;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GroupBlockRepository extends JpaRepository<GroupBlock, Long> {

    boolean existsByGroupIdAndUserId(Long groupId, Long userId);

    Optional<GroupBlock> findByGroupIdAndUserId(Long groupId, Long userId);

    List<GroupBlock> findByGroupIdOrderByBlockedAtDesc(Long groupId);

    void deleteByGroupId(Long groupId);
}
