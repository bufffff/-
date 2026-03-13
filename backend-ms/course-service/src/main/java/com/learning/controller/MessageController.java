package com.learning.controller;

import com.learning.service.MessageService;
import com.learning.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/messages")
@RequiredArgsConstructor
public class MessageController {

    private final MessageService messageService;
    private final JwtUtil jwtUtil;

    /**
     * 按课程获取讨论 / 答疑消息列表，支持可选分页参数 page/size
     */
    @GetMapping
    public ResponseEntity<?> list(
        @RequestParam Long courseId,
        @RequestParam(required = false) Integer page,
        @RequestParam(required = false) Integer size
    ) {
        List<Map<String, Object>> list = messageService.listByCourse(courseId, page, size);
        return ResponseEntity.ok(list);
    }

    /**
     * 管理员：查看最近互动内容（课程讨论 + 一对一消息）
     */
    @GetMapping("/admin")
    public ResponseEntity<?> listForAdmin(
        @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        String role = getRole(authHeader);
        if (role == null || !"admin".equalsIgnoreCase(role)) {
            return ResponseEntity.status(403).body(Map.of("message", "无权限访问"));
        }
        return ResponseEntity.ok(messageService.listRecentForAdmin());
    }

    /**
     * 获取当前用户相关的一对一私信列表（用于 IM 历史记录）
     */
    @GetMapping("/private")
    public ResponseEntity<?> listPrivate(
        @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        Long userId = getUserId(authHeader);
        if (userId == null) {
            return ResponseEntity.status(401).body(Map.of("message", "请先登录"));
        }
        List<Map<String, Object>> list = messageService.listPrivateForUser(userId);
        return ResponseEntity.ok(list);
    }

    /**
     * 发送一对一私信（同时通过 WebSocket 实时推送，对方刷新后也能从数据库看到）
     */
    @PostMapping("/private")
    public ResponseEntity<?> createPrivate(
        @RequestHeader(value = "Authorization", required = false) String authHeader,
        @RequestBody Map<String, Object> body
    ) {
        Long senderId = getUserId(authHeader);
        if (senderId == null) {
            return ResponseEntity.status(401).body(Map.of("message", "请先登录"));
        }
        Object receiverIdObj = body.get("receiverId");
        String content = body.get("content") != null ? body.get("content").toString() : "";
        if (receiverIdObj == null || content.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "缺少 receiverId 或内容为空"));
        }
        Long receiverId = Long.valueOf(receiverIdObj.toString());
        return ResponseEntity.ok(messageService.createPrivateMessage(senderId, receiverId, content));
    }

    /**
     * 发表评论或回复
     */
    @PostMapping
    public ResponseEntity<?> create(
        @RequestHeader(value = "Authorization", required = false) String authHeader,
        @RequestBody Map<String, Object> body
    ) {
        Long userId = getUserId(authHeader);
        if (userId == null) return ResponseEntity.status(401).body(Map.of("message", "请先登录"));
        Object courseIdObj = body.get("courseId");
        String content = body.get("content") != null ? body.get("content").toString() : "";
        Long parentId = body.get("parentId") != null ? Long.valueOf(body.get("parentId").toString()) : null;
        if (courseIdObj == null || content.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "缺少 courseId 或内容为空"));
        }
        Long courseId = Long.valueOf(courseIdObj.toString());
        return ResponseEntity.ok(messageService.createMessage(userId, courseId, content, parentId));
    }

    /**
     * 删除评论：本人可删自己的评论，管理员可删所有
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(
        @RequestHeader(value = "Authorization", required = false) String authHeader,
        @PathVariable Long id
    ) {
        Long userId = getUserId(authHeader);
        String role = getRole(authHeader);
        if (userId == null) return ResponseEntity.status(401).body(Map.of("message", "请先登录"));
        boolean isAdmin = "admin".equalsIgnoreCase(role);
        try {
            messageService.deleteMessage(id, userId, isAdmin);
            return ResponseEntity.ok(Map.of("success", true));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    private Long getUserId(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) return null;
        try {
            return jwtUtil.getUserIdFromToken(authHeader.substring(7));
        } catch (Exception e) {
            return null;
        }
    }

    private String getRole(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) return null;
        try {
            return jwtUtil.getRoleFromToken(authHeader.substring(7));
        } catch (Exception e) {
            return null;
        }
    }
}

