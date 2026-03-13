package com.learning.controller;

import com.learning.dto.ChapterUpsertRequest;
import com.learning.dto.CourseUpsertRequest;
import com.learning.service.CourseService;
import com.learning.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/teacher")
@RequiredArgsConstructor
public class TeacherCourseController {

    private final CourseService courseService;
    private final JwtUtil jwtUtil;

    @GetMapping("/courses")
    public ResponseEntity<?> myCourses(
        @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        Long teacherId = requireTeacherId(authHeader);
        return ResponseEntity.ok(courseService.listByTeacher(teacherId));
    }

    @PostMapping("/courses")
    public ResponseEntity<?> createCourse(
        @RequestHeader(value = "Authorization", required = false) String authHeader,
        @RequestBody CourseUpsertRequest req
    ) {
        Long teacherId = requireTeacherId(authHeader);
        req.setId(null);
        return ResponseEntity.ok(courseService.upsertCourseAsTeacher(teacherId, req));
    }

    @PutMapping("/courses/{id}")
    public ResponseEntity<?> updateCourse(
        @RequestHeader(value = "Authorization", required = false) String authHeader,
        @PathVariable Long id,
        @RequestBody CourseUpsertRequest req
    ) {
        Long teacherId = requireTeacherId(authHeader);
        req.setId(id);
        return ResponseEntity.ok(courseService.upsertCourseAsTeacher(teacherId, req));
    }

    @PostMapping("/courses/{id}/submit")
    public ResponseEntity<?> submitForReview(
        @RequestHeader(value = "Authorization", required = false) String authHeader,
        @PathVariable Long id
    ) {
        Long teacherId = requireTeacherId(authHeader);
        courseService.submitCourseForReview(teacherId, id);
        return ResponseEntity.ok(Map.of("success", true));
    }

    @GetMapping("/courses/{id}/chapters")
    public ResponseEntity<?> getChapters(
        @RequestHeader(value = "Authorization", required = false) String authHeader,
        @PathVariable Long id
    ) {
        Long teacherId = requireTeacherId(authHeader);
        Map<String, Object> detail = courseService.getCourseDetail(id);
        Object owner = detail.get("teacherId");
        if (owner == null || !String.valueOf(owner).equals(String.valueOf(teacherId))) {
            return ResponseEntity.status(403).body(Map.of("message", "无权限"));
        }
        return ResponseEntity.ok(courseService.getChapters(id));
    }

    /**
     * 教师查看自己课程下学生的学习进度与学情（用于 /teacher/students 页面）
     */
    @GetMapping("/students/progress")
    public ResponseEntity<?> studentsProgress(
        @RequestHeader(value = "Authorization", required = false) String authHeader,
        @RequestParam(required = false) Long courseId
    ) {
        Long teacherId = requireTeacherId(authHeader);
        return ResponseEntity.ok(courseService.listStudentProgress(teacherId, courseId));
    }

    @PostMapping("/chapters")
    public ResponseEntity<?> upsertChapter(
        @RequestHeader(value = "Authorization", required = false) String authHeader,
        @RequestBody ChapterUpsertRequest req
    ) {
        Long teacherId = requireTeacherId(authHeader);
        return ResponseEntity.ok(courseService.upsertChapterAsTeacher(teacherId, req));
    }

    @DeleteMapping("/chapters/{chapterId}")
    public ResponseEntity<?> deleteChapter(
        @RequestHeader(value = "Authorization", required = false) String authHeader,
        @PathVariable Long chapterId
    ) {
        Long teacherId = requireTeacherId(authHeader);
        courseService.deleteChapterAsTeacher(teacherId, chapterId);
        return ResponseEntity.ok(Map.of("success", true));
    }

    private Long requireTeacherId(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new RuntimeException("未登录");
        }
        String token = authHeader.substring(7);
        String role = jwtUtil.getRoleFromToken(token);
        if (role == null || (!role.equalsIgnoreCase("teacher") && !role.equalsIgnoreCase("admin"))) {
            throw new RuntimeException("无权限");
        }
        Long id = jwtUtil.getUserIdFromToken(token);
        if (id == null) {
            throw new RuntimeException("未登录");
        }
        return id;
    }
}

