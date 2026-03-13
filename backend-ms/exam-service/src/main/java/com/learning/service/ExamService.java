package com.learning.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.learning.entity.Enrollment;
import com.learning.entity.Exam;
import com.learning.entity.ExamQuestion;
import com.learning.entity.ExamRecord;
import com.learning.entity.Question;
import com.learning.repository.EnrollmentRepository;
import com.learning.repository.ExamQuestionRepository;
import com.learning.repository.ExamRecordRepository;
import com.learning.repository.ExamRepository;
import com.learning.repository.QuestionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ExamService {

    private final ExamRepository examRepository;
    private final ExamQuestionRepository examQuestionRepository;
    private final QuestionRepository questionRepository;
    private final ExamRecordRepository examRecordRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listExams(Long courseId, Long userId, String role) {
        List<Exam> exams;

        // 管理员 / 教师 / 未登录：按原逻辑返回全部已发布考试（可选按课程过滤）
        boolean isStudent = role != null && "student".equalsIgnoreCase(role);
        if (!isStudent || userId == null) {
            exams = courseId != null
                ? examRepository.findByCourseId(courseId)
                : examRepository.findByStatus(Exam.Status.published);
            return exams.stream().map(this::toExamMap).collect(Collectors.toList());
        }

        // 学生：仅返回自己已选课程下的考试（课程 ID 在 enrollments 表中）
        List<Enrollment> enrollments = enrollmentRepository.findByUserId(userId);
        if (enrollments.isEmpty()) {
            return List.of();
        }
        var courseIds = enrollments.stream()
            .map(Enrollment::getCourseId)
            .collect(Collectors.toSet());

        if (courseId != null) {
            // 若显式指定 courseId，先判断是否已选该课
            if (!courseIds.contains(courseId)) {
                return List.of();
            }
            exams = examRepository.findByCourseId(courseId);
        } else {
            // 未指定课程：取所有已发布考试，再按选课课程过滤
            exams = examRepository.findByStatus(Exam.Status.published).stream()
                .filter(e -> e.getCourseId() == null || courseIds.contains(e.getCourseId()))
                .collect(Collectors.toList());
        }

        return exams.stream().map(this::toExamMap).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getExamWithQuestions(Long examId) {
        Exam exam = examRepository.findById(examId)
            .orElseThrow(() -> new RuntimeException("测试不存在"));
        Map<String, Object> map = toExamMap(exam);
        List<ExamQuestion> eqList = examQuestionRepository.findByExamIdOrderByOrderNumAsc(examId);
        List<Map<String, Object>> questions = new ArrayList<>();
        for (ExamQuestion eq : eqList) {
            questionRepository.findById(eq.getQuestionId()).ifPresent(q -> {
                Map<String, Object> qm = new HashMap<>();
                qm.put("id", q.getId());
                qm.put("type", q.getType().name());
                qm.put("title", q.getTitle());
                qm.put("options", parseJsonOptions(q.getOptions()));
                qm.put("answer", q.getAnswer());
                qm.put("score", eq.getScore() != null ? eq.getScore() : q.getScore());
                questions.add(qm);
            });
        }
        map.put("questions", questions);
        return map;
    }

    @Transactional
    public Map<String, Object> submitExam(Long userId, Long examId, String answersJson, Integer durationMinutes) {
        Exam exam = examRepository.findById(examId)
            .orElseThrow(() -> new RuntimeException("测试不存在"));
        List<ExamQuestion> eqList = examQuestionRepository.findByExamIdOrderByOrderNumAsc(examId);
        Map<String, String> answers;
        try {
            answers = objectMapper.readValue(
                answersJson != null ? answersJson : "{}",
                new TypeReference<Map<String, String>>() {}
            );
        } catch (Exception e) {
            answers = new HashMap<>();
        }
        int totalScore = 0;
        int gotScore = 0;
        int correctCount = 0;
        for (ExamQuestion eq : eqList) {
            Question q = questionRepository.findById(eq.getQuestionId()).orElse(null);
            if (q == null) continue;
            int score = eq.getScore() != null ? eq.getScore() : 10;
            totalScore += score;
            String userAnswer = answers.get(String.valueOf(q.getId()));
            if (userAnswer != null && userAnswer.trim().equalsIgnoreCase(q.getAnswer().trim())) {
                gotScore += score;
                correctCount++;
            }
        }
        int totalCount = eqList.size();
        BigDecimal accuracy = totalCount > 0
            ? BigDecimal.valueOf(correctCount * 100.0 / totalCount).setScale(2, RoundingMode.HALF_UP)
            : BigDecimal.ZERO;
        int isPassed = (exam.getPassingScore() != null && gotScore >= exam.getPassingScore()) ? 1 : 0;

        ExamRecord record = new ExamRecord();
        record.setUserId(userId);
        record.setExamId(examId);
        record.setAnswers(answersJson != null ? answersJson : "{}");
        record.setScore(gotScore);
        record.setAccuracy(accuracy);
        record.setDuration(durationMinutes);
        record.setIsPassed(isPassed);
        examRecordRepository.save(record);

        Map<String, Object> result = new HashMap<>();
        result.put("score", gotScore);
        result.put("totalScore", totalScore);
        result.put("accuracy", accuracy.doubleValue());
        result.put("correctCount", correctCount);
        result.put("totalCount", totalCount);
        result.put("isPassed", isPassed);
        result.put("submitTime", LocalDateTime.now().format(FMT));
        return result;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getMyExamRecords(Long userId) {
        return examRecordRepository.findByUserIdOrderBySubmittedAtDesc(userId).stream()
            .map(r -> {
                Map<String, Object> m = new HashMap<>();
                m.put("id", r.getId());
                m.put("examId", r.getExamId());
                m.put("score", r.getScore());
                m.put("accuracy", r.getAccuracy() != null ? r.getAccuracy().doubleValue() : 0);
                m.put("submittedAt", r.getSubmittedAt() != null ? r.getSubmittedAt().format(FMT) : "");
                examRepository.findById(r.getExamId()).ifPresent(ex -> m.put("examName", ex.getTitle()));
                return m;
            })
            .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getLastRecord(Long userId, Long examId) {
        List<ExamRecord> list = examRecordRepository.findByUserIdAndExamId(userId, examId);
        if (list.isEmpty()) return Map.of();
        ExamRecord r = list.get(0);
        Map<String, Object> m = new HashMap<>();
        m.put("examId", r.getExamId());
        m.put("score", r.getScore());
        m.put("accuracy", r.getAccuracy() != null ? r.getAccuracy().doubleValue() : 0);
        m.put("duration", r.getDuration());
        m.put("isPassed", r.getIsPassed());
        m.put("submittedAt", r.getSubmittedAt() != null ? r.getSubmittedAt().format(FMT) : "");
        examRepository.findById(r.getExamId()).ifPresent(ex -> m.put("examName", ex.getTitle()));
        return m;
    }

    /**
     * 统计某张试卷的提交人数与分数情况（教师维度使用）
     */
    @Transactional(readOnly = true)
    public Map<String, Object> getExamStats(Long examId) {
        Exam exam = examRepository.findById(examId)
            .orElseThrow(() -> new RuntimeException("测试不存在"));
        List<ExamRecord> records = examRecordRepository.findByExamId(examId);
        int submitCount = records.size();
        if (submitCount == 0) {
            Map<String, Object> m = new HashMap<>();
            m.put("examId", examId);
            m.put("title", exam.getTitle());
            m.put("submitCount", 0);
            m.put("avgScore", 0);
            m.put("maxScore", 0);
            m.put("minScore", 0);
            return m;
        }
        int sum = records.stream().mapToInt(r -> r.getScore() != null ? r.getScore() : 0).sum();
        int max = records.stream().mapToInt(r -> r.getScore() != null ? r.getScore() : 0).max().orElse(0);
        int min = records.stream().mapToInt(r -> r.getScore() != null ? r.getScore() : 0).min().orElse(0);
        BigDecimal avg = BigDecimal.valueOf(sum * 1.0 / submitCount)
            .setScale(2, RoundingMode.HALF_UP);

        Map<String, Object> m = new HashMap<>();
        m.put("examId", examId);
        m.put("title", exam.getTitle());
        m.put("submitCount", submitCount);
        m.put("avgScore", avg.doubleValue());
        m.put("maxScore", max);
        m.put("minScore", min);
        return m;
    }

    private Map<String, Object> toExamMap(Exam e) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", e.getId());
        m.put("courseId", e.getCourseId());
        m.put("title", e.getTitle());
        m.put("description", e.getDescription());
        m.put("duration", e.getDuration());
        m.put("totalScore", e.getTotalScore());
        m.put("passingScore", e.getPassingScore());
        m.put("status", e.getStatus() != null ? e.getStatus().name() : "draft");
        return m;
    }

    private Object parseJsonOptions(String options) {
        if (options == null || options.isBlank()) return null;
        try {
            return objectMapper.readValue(options, Object.class);
        } catch (Exception e) {
            return options;
        }
    }
}

