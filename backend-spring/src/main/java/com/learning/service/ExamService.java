package com.learning.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.learning.entity.*;
import com.learning.repository.*;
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
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listExams(Long courseId) {
        List<Exam> exams = courseId != null ? examRepository.findByCourseId(courseId) : examRepository.findByStatus(Exam.Status.published);
        return exams.stream().map(this::toExamMap).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getExamWithQuestions(Long examId) {
        Exam exam = examRepository.findById(examId).orElseThrow(() -> new RuntimeException("测试不存在"));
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
        Exam exam = examRepository.findById(examId).orElseThrow(() -> new RuntimeException("测试不存在"));
        List<ExamQuestion> eqList = examQuestionRepository.findByExamIdOrderByOrderNumAsc(examId);
        Map<String, String> answers;
        try {
            answers = objectMapper.readValue(answersJson != null ? answersJson : "{}", new TypeReference<Map<String, String>>() {});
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
        BigDecimal accuracy = totalCount > 0 ? BigDecimal.valueOf(correctCount * 100.0 / totalCount).setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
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
