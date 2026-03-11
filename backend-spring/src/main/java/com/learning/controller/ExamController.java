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
    public ResponseEntity<List<Map<String, Object>>> list(@RequestParam(required = false) Long courseId) {
        return ResponseEntity.ok(examService.listExams(courseId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getDetail(@PathVariable Long id) {
        return ResponseEntity.ok(examService.getExamWithQuestions(id));
    }

    @PostMapping("/submit")
    public ResponseEntity<?> submit(
        @RequestHeader(value = "Authorization", required = false) String authHeader,
        @RequestBody Map<String, Object> body
    ) {
        Long userId = getUserId(authHeader);
        if (userId == null) return ResponseEntity.status(401).body(Map.of("message", "请先登录"));
        Object examIdObj = body.get("examId");
        String answers = body.get("answers") != null ? body.get("answers").toString() : "{}";
        if (body.get("answers") instanceof Map) {
            try {
                answers = new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(body.get("answers"));
            } catch (Exception ignored) {}
        }
        Integer duration = body.get("duration") != null ? Integer.valueOf(body.get("duration").toString()) : 0;
        if (examIdObj == null) return ResponseEntity.badRequest().body(Map.of("message", "缺少 examId"));
        Long examId = Long.valueOf(examIdObj.toString());
        try {
            return ResponseEntity.ok(examService.submitExam(userId, examId, answers, duration));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @GetMapping("/records")
    public ResponseEntity<List<Map<String, Object>>> myRecords(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        Long userId = getUserId(authHeader);
        if (userId == null) return ResponseEntity.ok(List.of());
        return ResponseEntity.ok(examService.getMyExamRecords(userId));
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
