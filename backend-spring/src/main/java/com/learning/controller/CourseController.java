package com.learning.controller;

import com.learning.service.CourseService;
import com.learning.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/courses")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;
    private final JwtUtil jwtUtil;

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> list(@RequestParam(required = false) String status) {
        return ResponseEntity.ok(courseService.listPublishedCourses());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getDetail(@PathVariable Long id) {
        return ResponseEntity.ok(courseService.getCourseDetail(id));
    }

    @GetMapping("/{id}/chapters")
    public ResponseEntity<List<Map<String, Object>>> getChapters(@PathVariable Long id) {
        return ResponseEntity.ok(courseService.getChapters(id));
    }

    @PostMapping("/{id}/enroll")
    public ResponseEntity<?> enroll(@RequestHeader(value = "Authorization", required = false) String authHeader, @PathVariable Long id) {
        Long userId = getUserId(authHeader);
        if (userId == null) return ResponseEntity.status(401).body(Map.of("message", "请先登录"));
        try {
            courseService.enroll(userId, id);
            return ResponseEntity.ok(Map.of("success", true));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @PostMapping("/{id}/unenroll")
    public ResponseEntity<?> unenroll(@RequestHeader(value = "Authorization", required = false) String authHeader, @PathVariable Long id) {
        Long userId = getUserId(authHeader);
        if (userId == null) return ResponseEntity.status(401).body(Map.of("message", "请先登录"));
        courseService.unenroll(userId, id);
        return ResponseEntity.ok(Map.of("success", true));
    }

    @GetMapping("/my")
    public ResponseEntity<List<Map<String, Object>>> myEnrollments(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        Long userId = getUserId(authHeader);
        if (userId == null) return ResponseEntity.status(401).body(List.of());
        return ResponseEntity.ok(courseService.myEnrollments(userId));
    }

    private Long getUserId(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) return null;
        try {
            return jwtUtil.getUserIdFromToken(authHeader.substring(7));
        } catch (Exception e) {
            return null;
        }
    }
}
