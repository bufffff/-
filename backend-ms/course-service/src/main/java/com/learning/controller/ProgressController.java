package com.learning.controller;

import com.learning.service.ProgressService;
import com.learning.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/progress")
@RequiredArgsConstructor
public class ProgressController {

    private final ProgressService progressService;
    private final JwtUtil jwtUtil;

    @PostMapping
    public ResponseEntity<?> save(
        @RequestHeader(value = "Authorization", required = false) String authHeader,
        @RequestBody Map<String, Object> body
    ) {
        Long userId = getUserId(authHeader);
        if (userId == null) return ResponseEntity.status(401).body(Map.of("message", "请先登录"));
        Object courseId = body.get("courseId");
        Object chapterId = body.get("chapterId");
        Object time = body.get("time");
        Object duration = body.get("duration");
        if (courseId == null || chapterId == null) return ResponseEntity.badRequest().body(Map.of("message", "缺少 courseId 或 chapterId"));
        progressService.saveProgress(
            userId,
            toLong(courseId),
            toLong(chapterId),
            toInt(time),
            toInt(duration)
        );
        return ResponseEntity.ok(Map.of("success", true));
    }

    @GetMapping("/{courseId}")
    public ResponseEntity<?> getByCourse(
        @RequestHeader(value = "Authorization", required = false) String authHeader,
        @PathVariable Long courseId
    ) {
        Long userId = getUserId(authHeader);
        if (userId == null) return ResponseEntity.status(401).body(Map.of("message", "请先登录"));
        return ResponseEntity.ok(progressService.getProgressByCourse(userId, courseId));
    }

    @GetMapping
    public ResponseEntity<?> getAll(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        Long userId = getUserId(authHeader);
        if (userId == null) return ResponseEntity.status(401).body(Map.of());
        return ResponseEntity.ok(progressService.getAllProgress(userId));
    }

    private Long getUserId(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) return null;
        try {
            return jwtUtil.getUserIdFromToken(authHeader.substring(7));
        } catch (Exception e) {
            return null;
        }
    }

    private static Long toLong(Object o) {
        if (o == null) return null;
        if (o instanceof Number) return ((Number) o).longValue();
        try {
            return Long.parseLong(o.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Integer toInt(Object o) {
        if (o == null) return null;
        if (o instanceof Number) return ((Number) o).intValue();
        try {
            return Integer.parseInt(o.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}

