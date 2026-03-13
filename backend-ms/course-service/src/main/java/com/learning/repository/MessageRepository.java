package com.learning.repository;

import com.learning.entity.Message;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MessageRepository extends JpaRepository<Message, Long> {

    List<Message> findByCourseIdOrderByCreatedAtAsc(Long courseId);

    Page<Message> findByCourseIdOrderByCreatedAtAsc(Long courseId, Pageable pageable);

    List<Message> findByParentIdOrderByCreatedAtAsc(Long parentId);

    List<Message> findByTypeAndSenderIdOrTypeAndReceiverIdOrderByCreatedAtAsc(
        String type1, Long senderId, String type2, Long receiverId
    );

    /**
     * 管理员查看最近互动内容（按时间倒序，限制条数）
     */
    List<Message> findTop200ByOrderByCreatedAtDesc();
}

