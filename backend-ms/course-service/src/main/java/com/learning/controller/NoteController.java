package com.learning.controller;

import com.learning.service.NoteService;
import com.learning.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/notes")
@RequiredArgsConstructor
public class NoteController {

    private final NoteService noteService;
    private final JwtUtil jwtUtil;

    @GetMapping
    public ResponseEntity<?> list(
        @RequestHeader(value = "Authorization", required = false) String authHeader,
        @RequestParam(required = false) Long courseId,
        @RequestParam(required = false) Long chapterId
    ) {
        Long userId = getUserId(authHeader);
        if (userId == null) return ResponseEntity.status(401).body(Map.of("message", "请先登录"));
        List<Map<String, Object>> list = noteService.getNotesByUser(userId, courseId, chapterId);
        return ResponseEntity.ok(list);
    }

    @PostMapping
    public ResponseEntity<?> create(
        @RequestHeader(value = "Authorization", required = false) String authHeader,
        @RequestBody Map<String, Object> body
    ) {
        Long userId = getUserId(authHeader);
        if (userId == null) return ResponseEntity.status(401).body(Map.of("message", "请先登录"));
        String content = (String) body.get("content");
        Long chapterId = body.get("chapterId") != null ? Long.valueOf(body.get("chapterId").toString()) : null;
        Integer position = body.get("position") != null ? Integer.valueOf(body.get("position").toString()) : 0;
        if (chapterId == null) return ResponseEntity.badRequest().body(Map.of("message", "缺少 chapterId"));
        return ResponseEntity.ok(noteService.createNote(userId, content, chapterId, position));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> update(
        @RequestHeader(value = "Authorization", required = false) String authHeader,
        @PathVariable Long id,
        @RequestBody Map<String, Object> body
    ) {
        Long userId = getUserId(authHeader);
        if (userId == null) {
            return ResponseEntity.status(401).body(Map.of("message", "请先登录"));
        }
        String content = body.get("content") != null ? body.get("content").toString() : null;
        Integer position = body.get("position") != null
            ? Integer.valueOf(body.get("position").toString())
            : null;
        try {
            return ResponseEntity.ok(noteService.updateNote(id, userId, content, position));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(
        @RequestHeader(value = "Authorization", required = false) String authHeader,
        @PathVariable Long id
    ) {
        Long userId = getUserId(authHeader);
        if (userId == null) return ResponseEntity.status(401).body(Map.of("message", "请先登录"));
        try {
            noteService.deleteNote(id, userId);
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
}

