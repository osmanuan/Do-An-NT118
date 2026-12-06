package com.studyy.group.repository;

import com.studyy.group.entity.GroupMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface GroupMemberRepository extends JpaRepository<GroupMember, Long> {

    Optional<GroupMember> findByGroupIdAndUserId(Long groupId, Long userId);

    boolean existsByGroupIdAndUserId(Long groupId, Long userId);

    long countByGroupId(Long groupId);

    List<GroupMember> findByGroupIdOrderByJoinedAtAsc(Long groupId);

    List<GroupMember> findByUserId(Long userId);

    @Query("select m.groupId, count(m) from GroupMember m where m.groupId in :ids group by m.groupId")
    List<Object[]> countByGroupIds(Collection<Long> ids);

    void deleteByGroupId(Long groupId);
}
