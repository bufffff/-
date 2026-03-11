package com.learning.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 根路径与健康检查，避免直接访问 8080 返回 403
 */
@RestController
public class HomeController {

    @GetMapping("/")
    public ResponseEntity<Map<String, String>> home() {
        return ResponseEntity.ok(Map.of(
            "message", "在线学习平台 API 服务",
            "docs", "请使用前端访问 http://localhost:5173 ，接口示例: POST /auth/login"
        ));
    }
}
