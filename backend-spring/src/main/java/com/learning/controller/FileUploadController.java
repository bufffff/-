package com.learning.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/files")
public class FileUploadController {

    private static final long MAX_VIDEO_BYTES = 1024L * 1024L * 1024L; // 1GB

    @PostMapping("/upload/video")
    public ResponseEntity<?> uploadVideo(@RequestParam("file") MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "请选择要上传的视频文件"));
        }
        if (file.getSize() > MAX_VIDEO_BYTES) {
            return ResponseEntity.badRequest().body(Map.of("message", "视频文件过大（限制 1GB）"));
        }

        String contentType = file.getContentType();
        // 允许常见视频类型（有些浏览器/系统可能拿不到 contentType，因此也允许为空）
        if (contentType != null && !contentType.startsWith("video/")) {
            return ResponseEntity.badRequest().body(Map.of("message", "仅支持上传视频文件"));
        }

        String original = StringUtils.cleanPath(file.getOriginalFilename() == null ? "video" : file.getOriginalFilename());
        String ext = "";
        int dot = original.lastIndexOf('.');
        if (dot >= 0 && dot < original.length() - 1) ext = original.substring(dot).toLowerCase();
        if (ext.isBlank()) ext = ".mp4";

        String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String filename = date + "_" + UUID.randomUUID().toString().replace("-", "") + ext;

        Path dir = Paths.get("uploads", "videos").toAbsolutePath().normalize();
        Files.createDirectories(dir);
        Path target = dir.resolve(filename);
        file.transferTo(target.toFile());

        // 注意：服务配置了 context-path=/api，因此前端可直接使用 /api/uploads/videos/xxx.mp4
        String url = "/api/uploads/videos/" + filename;

        return ResponseEntity.ok(Map.of(
            "success", true,
            "url", url,
            "filename", filename,
            "size", file.getSize()
        ));
    }
}

