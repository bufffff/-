package com.learning.controller;

import com.learning.service.ExamService;
import com.learning.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/exams")
@RequiredArgsConstructor
public class ExamController {

    private final ExamService examService;
    private final JwtUtil jwtUtil;

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> list(
        @RequestHeader(value = "Authorization", required = false) String authHeader,
        @RequestParam(required = false) Long courseId
    ) {
        Long userId = getUserId(authHeader);
        String role = getRole(authHeader);
        return ResponseEntity.ok(examService.listExams(courseId, userId, role));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getDetail(@PathVariable Long id) {
        return ResponseEntity.ok(examService.getExamWithQuestions(id));
    }

    /**
     * 与前端对齐：开始考试接口，目前主要用于标记开始，直接返回成功即可。
     */
    @PostMapping("/{id}/start")
    public ResponseEntity<Map<String, Object>> start(@PathVariable Long id) {
        return ResponseEntity.ok(Map.of(
            "success", true,
            "examId", id
        ));
    }

    @PostMapping("/submit")
    public ResponseEntity<?> submit(
        @RequestHeader(value = "Authorization", required = false) String authHeader,
        @RequestBody Map<String, Object> body
    ) {
        Long userId = getUserId(authHeader);
        if (userId == null) {
            return ResponseEntity.status(401).body(Map.of("message", "请先登录"));
        }
        Object examIdObj = body.get("examId");
        String answers = body.get("answers") != null ? body.get("answers").toString() : "{}";
        if (body.get("answers") instanceof Map) {
            try {
                answers = new com.fasterxml.jackson.databind.ObjectMapper()
                    .writeValueAsString(body.get("answers"));
            } catch (Exception ignored) {
            }
        }
        Integer duration = body.get("duration") != null
            ? Integer.valueOf(body.get("duration").toString())
            : 0;
        if (examIdObj == null) {
            return ResponseEntity.badRequest().body(Map.of("message", "缺少 examId"));
        }
        Long examId = Long.valueOf(examIdObj.toString());
        try {
            return ResponseEntity.ok(examService.submitExam(userId, examId, answers, duration));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @GetMapping("/records")
    public ResponseEntity<List<Map<String, Object>>> myRecords(
        @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        Long userId = getUserId(authHeader);
        if (userId == null) {
            return ResponseEntity.ok(List.of());
        }
        return ResponseEntity.ok(examService.getMyExamRecords(userId));
    }

    /**
     * 与前端对齐：获取单场考试最新成绩。
     */
    @GetMapping("/{id}/result")
    public ResponseEntity<?> getResult(
        @RequestHeader(value = "Authorization", required = false) String authHeader,
        @PathVariable Long id
    ) {
        Long userId = getUserId(authHeader);
        if (userId == null) {
            return ResponseEntity.status(401).body(Map.of("message", "请先登录"));
        }
        return ResponseEntity.ok(examService.getLastRecord(userId, id));
    }

    /**
     * 教师查看某张试卷的整体情况（提交人数、均分等）
     */
    @GetMapping("/{id}/stats")
    public ResponseEntity<?> getStats(
        @RequestHeader(value = "Authorization", required = false) String authHeader,
        @PathVariable Long id
    ) {
        String role = getRole(authHeader);
        if (role == null || (!role.equalsIgnoreCase("teacher") && !role.equalsIgnoreCase("admin"))) {
            return ResponseEntity.status(403).body(Map.of("message", "无权限访问"));
        }
        return ResponseEntity.ok(examService.getExamStats(id));
    }

    private Long getUserId(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return null;
        }
        try {
            return jwtUtil.getUserIdFromToken(authHeader.substring(7));
        } catch (Exception e) {
            return null;
        }
    }

    private String getRole(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return null;
        }
        try {
            return jwtUtil.getRoleFromToken(authHeader.substring(7));
        } catch (Exception e) {
            return null;
        }
    }
}


