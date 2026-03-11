package com.learning.service;

import com.learning.entity.Chapter;
import com.learning.entity.LearningProgress;
import com.learning.repository.ChapterRepository;
import com.learning.repository.EnrollmentRepository;
import com.learning.repository.LearningProgressRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProgressService {

    private final LearningProgressRepository progressRepository;
    private final ChapterRepository chapterRepository;
    private final EnrollmentRepository enrollmentRepository;

    @Transactional
    public void saveProgress(Long userId, Long courseId, Long chapterId, Integer timeSeconds, Integer durationSeconds) {
        LearningProgress p = progressRepository.findByUserIdAndChapterId(userId, chapterId).orElse(new LearningProgress());
        p.setUserId(userId);
        p.setChapterId(chapterId);
        p.setLastPosition(timeSeconds != null ? timeSeconds : 0);
        p.setStudyDuration(durationSeconds != null ? durationSeconds : 0);
        p.setProgress(durationSeconds != null && durationSeconds > 0 && timeSeconds != null
            ? Math.min(100, (timeSeconds * 100) / durationSeconds) : (p.getProgress() != null ? p.getProgress() : 0));
        if (p.getProgress() != null && p.getProgress() >= 100) p.setIsCompleted(1);
        progressRepository.save(p);

        // 同步课程维度进度到 enrollments（供“我的课程/学习申请”等页面使用）
        enrollmentRepository.findByUserIdAndCourseId(userId, courseId).ifPresent(en -> {
            List<Chapter> chapters = chapterRepository.findByCourseIdOrderByOrderNumAsc(courseId);
            if (chapters == null || chapters.isEmpty()) {
                en.setProgress(0);
            } else {
                Map<Long, LearningProgress> pm = progressRepository.findByUserId(userId).stream()
                    .collect(Collectors.toMap(LearningProgress::getChapterId, Function.identity(), (a, b) -> a));
                int sum = 0;
                for (Chapter ch : chapters) {
                    LearningProgress cp = pm.get(ch.getId());
                    sum += cp != null && cp.getProgress() != null ? cp.getProgress() : 0;
                }
                int courseProgress = (int) Math.round(sum * 1.0 / chapters.size());
                en.setProgress(Math.max(0, Math.min(100, courseProgress)));
            }
            en.setLastStudyTime(LocalDateTime.now());
            enrollmentRepository.save(en);
        });
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getProgressByCourse(Long userId, Long courseId) {
        List<Chapter> chapters = chapterRepository.findByCourseIdOrderByOrderNumAsc(courseId);
        Map<String, Object> result = new HashMap<>();
        Map<String, Object> byChapter = new HashMap<>();
        for (Chapter ch : chapters) {
            LearningProgress p = progressRepository.findByUserIdAndChapterId(userId, ch.getId()).orElse(null);
            if (p != null) {
                Map<String, Object> m = new HashMap<>();
                m.put("time", p.getLastPosition());
                m.put("percentage", p.getProgress());
                m.put("duration", p.getStudyDuration());
                m.put("updatedAt", p.getUpdatedAt());
                byChapter.put(String.valueOf(ch.getId()), m);
            }
        }
        result.put("courseId", courseId);
        result.put("chapters", byChapter);
        return result;
    }

    @Transactional(readOnly = true)
    public Map<String, Map<String, Object>> getAllProgress(Long userId) {
        List<LearningProgress> list = progressRepository.findByUserId(userId);
        Map<String, Map<String, Object>> byCourse = new HashMap<>();
        for (LearningProgress p : list) {
            Long courseId = chapterRepository.findById(p.getChapterId())
                .map(ch -> ch.getCourseId()).orElse(null);
            if (courseId == null) continue;
            String cid = String.valueOf(courseId);
            byCourse.putIfAbsent(cid, new HashMap<>());
            Map<String, Object> m = new HashMap<>();
            m.put("time", p.getLastPosition());
            m.put("percentage", p.getProgress());
            m.put("duration", p.getStudyDuration());
            m.put("updatedAt", p.getUpdatedAt());
            byCourse.get(cid).put(String.valueOf(p.getChapterId()), m);
        }
        return byCourse;
    }
}
