package com.learning;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 在线学习平台 - Spring Boot 启动类
 * 技术选型：Vue3 前端 + Spring Boot RESTful API + MySQL + Redis + WebSocket
 */
@SpringBootApplication
public class OnlineLearningApplication {

    public static void main(String[] args) {
        SpringApplication.run(OnlineLearningApplication.class, args);
    }
}
