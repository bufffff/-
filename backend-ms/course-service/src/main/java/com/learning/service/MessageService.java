package com.learning.service;

import com.learning.entity.Course;
import com.learning.entity.Message;
import com.learning.entity.User;
import com.learning.repository.CourseRepository;
import com.learning.repository.MessageRepository;
import com.learning.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MessageService {

    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final CourseRepository courseRepository;

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    /**
     * 按课程获取讨论 / 答疑消息列表，支持可选分页：
     * - 未传 page/size 时返回该课程全部消息（兼容旧逻辑）
     * - 传入 page/size 时只返回对应页的数据
     */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> listByCourse(Long courseId, Integer page, Integer size) {
        List<Message> list;
        if (page != null && size != null && page >= 0 && size > 0) {
            var pageable = org.springframework.data.domain.PageRequest.of(page, size);
            list = messageRepository.findByCourseIdOrderByCreatedAtAsc(courseId, pageable).getContent();
        } else {
            list = messageRepository.findByCourseIdOrderByCreatedAtAsc(courseId);
        }
        Map<Long, User> cache = new HashMap<>();
        return list.stream()
            .map(m -> toDto(m, cache))
            .collect(Collectors.toList());
    }

    /**
     * 获取与当前用户相关的一对一私信（type = 'private'）
     */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> listPrivateForUser(Long userId) {
        List<Message> list = messageRepository
            .findByTypeAndSenderIdOrTypeAndReceiverIdOrderByCreatedAtAsc("private", userId, "private", userId);
        Map<Long, User> cache = new HashMap<>();
        return list.stream()
            .map(m -> toDto(m, cache))
            .collect(Collectors.toList());
    }

    /**
     * 管理员查看最近互动内容（课程讨论 + 私信），带简单本地缓存：
     * - 结果保存在内存中 30 秒，降低数据库压力
     */
    private volatile List<Map<String, Object>> cachedAdminMessages;
    private volatile long cachedAdminMessagesAt = 0L;
    private static final long ADMIN_MESSAGES_TTL_MS = 30_000L;

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listRecentForAdmin() {
        long now = System.currentTimeMillis();
        if (cachedAdminMessages != null && (now - cachedAdminMessagesAt) < ADMIN_MESSAGES_TTL_MS) {
            return cachedAdminMessages;
        }

        List<Message> list = messageRepository.findTop200ByOrderByCreatedAtDesc();
        Map<Long, User> userCache = new HashMap<>();
        Map<Long, Course> courseCache = new HashMap<>();
        List<Map<String, Object>> result = list.stream()
            .map(m -> toAdminDto(m, userCache, courseCache))
            .collect(Collectors.toList());

        cachedAdminMessages = result;
        cachedAdminMessagesAt = now;
        return result;
    }

    /**
     * 创建一对一私信消息（不关联课程）
     */
    @Transactional
    public Map<String, Object> createPrivateMessage(Long senderId, Long receiverId, String content) {
        Message m = new Message();
        m.setSenderId(senderId);
        m.setReceiverId(receiverId);
        m.setContent(content != null ? content : "");
        m.setType("private");
        m.setIsRead(0);
        Message saved = messageRepository.save(m);
        Map<Long, User> cache = new HashMap<>();
        return toDto(saved, cache);
    }

    @Transactional
    public Map<String, Object> createMessage(Long userId, Long courseId, String content, Long parentId) {
        Message m = new Message();
        m.setCourseId(courseId);
        m.setSenderId(userId);
        m.setContent(content != null ? content : "");
        m.setType("public");
        m.setIsRead(0);
        m.setParentId(parentId);
        Message saved = messageRepository.save(m);
        Map<Long, User> cache = new HashMap<>();
        return toDto(saved, cache);
    }

    @Transactional
    public void deleteMessage(Long messageId, Long currentUserId, boolean isAdmin) {
        Message m = messageRepository.findById(messageId)
            .orElseThrow(() -> new RuntimeException("评论不存在"));
        if (!isAdmin && !m.getSenderId().equals(currentUserId)) {
            throw new RuntimeException("无权删除该评论");
        }
        // 可选：同时删除其子回复
        List<Message> replies = messageRepository.findByParentIdOrderByCreatedAtAsc(m.getId());
        messageRepository.deleteAll(replies);
        messageRepository.delete(m);
    }

    private Map<String, Object> toDto(Message m, Map<Long, User> cache) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", m.getId());
        map.put("courseId", m.getCourseId());
        map.put("parentId", m.getParentId());
        map.put("userId", m.getSenderId());
        map.put("receiverId", m.getReceiverId());
        map.put("content", m.getContent());
        map.put("time", m.getCreatedAt() != null ? m.getCreatedAt().format(FMT) : "");
        User u = null;
        if (m.getSenderId() != null) {
            u = cache.computeIfAbsent(m.getSenderId(), id -> userRepository.findById(id).orElse(null));
        }
        map.put("userName", u != null
            ? (u.getRealName() != null && !u.getRealName().isBlank() ? u.getRealName() : u.getUsername())
            : "用户" + m.getSenderId());
        map.put("role", u != null && u.getRole() != null ? u.getRole().name() : "student");
        return map;
    }

    private Map<String, Object> toAdminDto(Message m, Map<Long, User> userCache, Map<Long, Course> courseCache) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", m.getId());
        map.put("content", m.getContent());
        map.put("time", m.getCreatedAt() != null ? m.getCreatedAt().format(FMT) : "");

        User sender = null;
        if (m.getSenderId() != null) {
            sender = userCache.computeIfAbsent(m.getSenderId(), id -> userRepository.findById(id).orElse(null));
        }
        String senderName = sender != null
            ? (sender.getRealName() != null && !sender.getRealName().isBlank() ? sender.getRealName() : sender.getUsername())
            : "用户" + m.getSenderId();
        map.put("userName", senderName);

        // 互动类型：课程公共消息按 parentId 区分答疑/讨论，私信为 IM
        String type = "discussion";
        String typeLabel = "讨论";
        if ("private".equalsIgnoreCase(m.getType())) {
            type = "im";
            typeLabel = "即时消息";
        } else if (m.getParentId() == null) {
            type = "qa";
            typeLabel = "课程答疑";
        }
        map.put("type", type);
        map.put("typeLabel", typeLabel);

        // 所属对象：课程名或对话对象
        String target = "";
        if (m.getCourseId() != null) {
            Course c = courseCache.computeIfAbsent(m.getCourseId(),
                id -> courseRepository.findById(id).orElse(null));
            target = c != null ? c.getTitle() : ("课程#" + m.getCourseId());
        } else if ("private".equalsIgnoreCase(m.getType()) && m.getReceiverId() != null) {
            User receiver = userCache.computeIfAbsent(m.getReceiverId(), id -> userRepository.findById(id).orElse(null));
            String receiverName = receiver != null
                ? (receiver.getRealName() != null && !receiver.getRealName().isBlank() ? receiver.getRealName() : receiver.getUsername())
                : "用户" + m.getReceiverId();
            target = "与 " + receiverName + " 对话";
        }
        map.put("target", target);

        // 简单状态字段：目前全部视为 normal，前端可本地标记为 handled
        map.put("status", "normal");

        return map;
    }
}

