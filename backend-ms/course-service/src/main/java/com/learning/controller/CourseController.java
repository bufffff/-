package com.learning.controller;

import com.learning.entity.Chapter;
import com.learning.entity.Course;
import com.learning.entity.Enrollment;
import com.learning.repository.ChapterRepository;
import com.learning.repository.CourseRepository;
import com.learning.repository.EnrollmentRepository;
import com.learning.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 课程微服务 - 提供课程列表、详情以及「我的课程」等接口
 * 网关将 /api/courses/** 转发到本服务
 */
@RestController
@RequestMapping
@RequiredArgsConstructor
public class CourseController {

    private final CourseRepository courseRepository;
    private final ChapterRepository chapterRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final JwtUtil jwtUtil;

    @GetMapping("/courses")
    public ResponseEntity<List<Map<String, Object>>> listCourses() {
        List<Course> list = courseRepository.findByStatus(Course.Status.published);
        return ResponseEntity.ok(list.stream().map(this::toCourseMap).collect(Collectors.toList()));
    }

    @GetMapping("/courses/{id}")
    public ResponseEntity<Map<String, Object>> getCourse(@PathVariable Long id) {
        Course c = courseRepository.findById(id).orElseThrow(() -> new RuntimeException("课程不存在"));
        return ResponseEntity.ok(toCourseMap(c));
    }

    /**
     * 选课
     */
    @PostMapping("/courses/{id}/enroll")
    public ResponseEntity<?> enroll(@RequestHeader(value = "Authorization", required = false) String authHeader,
                                    @PathVariable Long id) {
        Long userId = getUserId(authHeader);
        if (userId == null) {
            return ResponseEntity.status(401).body(Map.of("message", "请先登录"));
        }
        if (enrollmentRepository.existsByUserIdAndCourseId(userId, id)) {
            return ResponseEntity.ok(Map.of("success", true));
        }
        Course course = courseRepository.findById(id).orElseThrow(() -> new RuntimeException("课程不存在"));
        if (course.getStatus() != Course.Status.published) {
            return ResponseEntity.badRequest().body(Map.of("message", "课程未开放选课"));
        }
        Enrollment e = new Enrollment();
        e.setUserId(userId);
        e.setCourseId(id);
        e.setProgress(0);
        enrollmentRepository.save(e);
        course.setStudentCount(course.getStudentCount() == null ? 1 : course.getStudentCount() + 1);
        courseRepository.save(course);
        return ResponseEntity.ok(Map.of("success", true));
    }

    /**
     * 退课
     */
    @PostMapping("/courses/{id}/unenroll")
    public ResponseEntity<?> unenroll(@RequestHeader(value = "Authorization", required = false) String authHeader,
                                      @PathVariable Long id) {
        Long userId = getUserId(authHeader);
        if (userId == null) {
            return ResponseEntity.status(401).body(Map.of("message", "请先登录"));
        }
        enrollmentRepository.findByUserIdAndCourseId(userId, id)
            .ifPresent(enrollmentRepository::delete);
        courseRepository.findById(id).ifPresent(c -> {
            Integer sc = c.getStudentCount();
            c.setStudentCount(sc == null || sc <= 0 ? 0 : sc - 1);
            courseRepository.save(c);
        });
        return ResponseEntity.ok(Map.of("success", true));
    }

    /**
     * 按课程获取章节列表：前端 CourseDetail / LearningPage 使用
     */
    @GetMapping("/courses/{id}/chapters")
    public ResponseEntity<List<Map<String, Object>>> getChapters(@PathVariable Long id) {
        List<Chapter> list = chapterRepository.findByCourseIdOrderByOrderNumAsc(id);
        List<Map<String, Object>> result = list.stream().map(ch -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", ch.getId());
            m.put("courseId", ch.getCourseId());
            m.put("parentId", ch.getParentId());
            m.put("title", ch.getTitle());
            m.put("description", ch.getDescription());
            m.put("orderNum", ch.getOrderNum());
            m.put("videoUrl", ch.getVideoUrl());
            m.put("videoDuration", ch.getVideoDuration());
            m.put("isFree", ch.getIsFree());
            return m;
        }).collect(Collectors.toList());
        return ResponseEntity.ok(result);
    }

    /**
     * 我的选课列表：前端用于课程中心「已选课」、个人中心学习记录等
     */
    @GetMapping("/courses/my")
    public ResponseEntity<?> myCourses(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        Long userId = getUserId(authHeader);
        if (userId == null) {
            // 与单体版保持一致：未登录返回空数组，而不是 400
            return ResponseEntity.ok(List.of());
        }
        List<Enrollment> list = enrollmentRepository.findByUserId(userId);
        List<Map<String, Object>> result = list.stream().map(en -> {
            Map<String, Object> m = new HashMap<>();
            m.put("courseId", en.getCourseId());
            m.put("progress", en.getProgress());
            m.put("lastStudyTime", en.getLastStudyTime());
            courseRepository.findById(en.getCourseId())
                .ifPresent(c -> m.put("courseTitle", c.getTitle()));
            return m;
        }).collect(Collectors.toList());
        return ResponseEntity.ok(result);
    }

    private Long getUserId(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) return null;
        String token = authHeader.substring(7);
        try {
            return jwtUtil.getUserIdFromToken(token);
        } catch (Exception e) {
            return null;
        }
    }

    private Map<String, Object> toCourseMap(Course c) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", c.getId());
        m.put("title", c.getTitle());
        m.put("description", c.getDescription());
        m.put("cover", c.getCover());
        m.put("category", c.getCategory());
        m.put("teacherId", c.getTeacherId());
        m.put("status", c.getStatus() != null ? c.getStatus().name() : "draft");
        m.put("studentCount", c.getStudentCount() != null ? c.getStudentCount() : 0);
        m.put("totalChapters", c.getTotalChapters() != null ? c.getTotalChapters() : 0);
        m.put("totalDuration", c.getTotalDuration() != null ? c.getTotalDuration() : 0);
        m.put("price", c.getPrice() != null ? c.getPrice().doubleValue() : 0);
        return m;
    }
}

