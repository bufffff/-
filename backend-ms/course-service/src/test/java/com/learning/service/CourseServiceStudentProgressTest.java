package com.learning.service;

import com.learning.entity.Course;
import com.learning.repository.CourseRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Map;

/**
 * 课程服务基础集成测试示例：
 * - 验证 listStudentProgress 能在真实数据库数据下正常返回结果
 *
 * 运行方式（Windows）：
 * cd backend-ms\course-service
 * mvnw test
 */
@SpringBootTest
class CourseServiceStudentProgressTest {

    @Autowired
    private CourseService courseService;

    @Autowired
    private CourseRepository courseRepository;

    @Test
    void listStudentProgress_shouldWorkForTeacherCourse() {
        // 从数据库中找一门课程，并取出授课教师 ID
        Course course = courseRepository.findAll().stream()
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("测试前请先执行 docs/database.sql 初始化课程数据"));

        Long teacherId = course.getTeacherId();
        Long courseId = course.getId();

        List<Map<String, Object>> progressList = courseService.listStudentProgress(teacherId, courseId);

        // 即使当前还没有学生选课，也应返回非 null 的列表
        Assertions.assertNotNull(progressList, "学情列表不应为 null");
        // 如果有数据，检查至少包含 name 与 course 字段
        if (!progressList.isEmpty()) {
            Map<String, Object> row = progressList.get(0);
            Assertions.assertTrue(row.containsKey("name"), "学情记录应包含学生姓名字段 name");
            Assertions.assertTrue(row.containsKey("course"), "学情记录应包含课程名称字段 course");
        }
    }
}

