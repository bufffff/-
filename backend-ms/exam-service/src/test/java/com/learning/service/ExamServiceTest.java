package com.learning.service;

import com.learning.entity.Exam;
import com.learning.repository.ExamRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Map;

/**
 * 考试服务基础集成测试示例：
 * - 验证 Spring 容器能正常启动
 * - 验证 getExamStats 接口在真实数据库数据下能正常返回结果
 *
 * 运行方式（Windows）：
 * cd backend-ms\exam-service
 * mvnw test
 */
@SpringBootTest
class ExamServiceTest {

    @Autowired
    private ExamService examService;

    @Autowired
    private ExamRepository examRepository;

    @Test
    void getExamStats_shouldWorkOnExistingExam() {
        Exam exam = examRepository.findAll().stream().findFirst()
            .orElseThrow(() -> new IllegalStateException("测试前请先执行 docs/database.sql 初始化考试数据"));

        Map<String, Object> stats = examService.getExamStats(exam.getId());

        Assertions.assertNotNull(stats, "统计结果不应为 null");
        Assertions.assertEquals(exam.getId(), stats.get("examId"), "统计结果中的 examId 应与考试一致");
        Assertions.assertTrue(stats.containsKey("submitCount"), "统计结果中应包含 submitCount 字段");
    }
}

