package com.studyy.group.repository;

import com.studyy.group.entity.GroupMessageFile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GroupMessageFileRepository extends JpaRepository<GroupMessageFile, Long> {

    /** Xoa theo id bang mot cau lenh DELETE, khong nap 5 MB noi dung vao bo nho. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from GroupMessageFile f where f.messageId = :messageId")
    void deleteByMessageId(@Param("messageId") Long messageId);

    /** Xoa moi tep cua mot nhom (khi xoa nhom). */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from GroupMessageFile f where f.messageId in "
            + "(select m.id from GroupMessage m where m.groupId = :groupId)")
    void deleteByGroupId(@Param("groupId") Long groupId);
}
