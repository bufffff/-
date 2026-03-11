package com.learning.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 根路径 - 网关将 / 转发到本服务，返回说明
 */
@RestController
public class HomeController {

    @GetMapping("/")
    public ResponseEntity<Map<String, String>> home() {
        return ResponseEntity.ok(Map.of(
            "message", "用户与认证微服务 (user-service)",
            "gateway", "请通过网关 http://localhost:8080 或前端 http://localhost:5173 访问"
        ));
    }
}
