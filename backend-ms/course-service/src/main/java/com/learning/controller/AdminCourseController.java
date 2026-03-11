package com.learning.controller;

import com.learning.entity.Course;
import com.learning.service.CourseService;
import com.learning.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/admin/courses")
@RequiredArgsConstructor
public class AdminCourseController {

    private final CourseService courseService;
    private final JwtUtil jwtUtil;

    @GetMapping
    public ResponseEntity<?> list(
        @RequestHeader(value = "Authorization", required = false) String authHeader,
        @RequestParam(required = false, defaultValue = "all") String status
    ) {
        requireAdmin(authHeader);
        if ("all".equalsIgnoreCase(status)) {
            return ResponseEntity.ok(courseService.listAll());
        }
        try {
            Course.Status st = Course.Status.valueOf(status.toLowerCase());
            return ResponseEntity.ok(courseService.listByStatus(st));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", "status 参数不合法"));
        }
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<?> approve(
        @RequestHeader(value = "Authorization", required = false) String authHeader,
        @PathVariable Long id
    ) {
        requireAdmin(authHeader);
        courseService.approveCourse(id);
        return ResponseEntity.ok(Map.of("success", true));
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<?> reject(
        @RequestHeader(value = "Authorization", required = false) String authHeader,
        @PathVariable Long id
    ) {
        requireAdmin(authHeader);
        courseService.rejectCourse(id);
        return ResponseEntity.ok(Map.of("success", true));
    }

    private void requireAdmin(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new RuntimeException("未登录");
        }
        String token = authHeader.substring(7);
        String role = jwtUtil.getRoleFromToken(token);
        if (role == null || !role.equalsIgnoreCase("admin")) {
            throw new RuntimeException("无权限");
        }
    }
}

