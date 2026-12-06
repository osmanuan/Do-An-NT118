package com.studyy.group.repository;

import com.studyy.group.entity.GroupMessage;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GroupMessageRepository extends JpaRepository<GroupMessage, Long> {

    /** Tin moi nhat truoc (khi mo man hinh); service dao lai thanh cu -> moi. */
    List<GroupMessage> findByGroupIdOrderByIdDesc(Long groupId, Pageable pageable);

    /** Tin sau moc {@code after}, cu -> moi (polling). */
    List<GroupMessage> findByGroupIdAndIdGreaterThanOrderByIdAsc(Long groupId, Long after, Pageable pageable);

    List<GroupMessage> findAllByGroupId(Long groupId);

    void deleteByGroupId(Long groupId);
}
