package com.learning.service;

import com.learning.entity.*;
import com.learning.repository.*;
import com.learning.dto.ChapterUpsertRequest;
import com.learning.dto.CourseUpsertRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CourseService {

    private final CourseRepository courseRepository;
    private final ChapterRepository chapterRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listPublishedCourses() {
        return courseRepository.findByStatus(Course.Status.published).stream()
            .map(this::toCourseMap)
            .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listByTeacher(Long teacherId) {
        return courseRepository.findByTeacherId(teacherId).stream()
            .map(this::toCourseMap)
            .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listByStatus(Course.Status status) {
        return courseRepository.findByStatus(status).stream()
            .map(this::toCourseMap)
            .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listAll() {
        return courseRepository.findAll().stream()
            .map(this::toCourseMap)
            .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getCourseDetail(Long courseId) {
        Course c = courseRepository.findById(courseId).orElseThrow(() -> new RuntimeException("课程不存在"));
        Map<String, Object> map = toCourseMap(c);
        User teacher = userRepository.findById(c.getTeacherId()).orElse(null);
        map.put("teacherName", teacher != null ? teacher.getRealName() != null ? teacher.getRealName() : teacher.getUsername() : "");
        return map;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getChapters(Long courseId) {
        return chapterRepository.findByCourseIdOrderByOrderNumAsc(courseId).stream()
            .map(this::toChapterMap)
            .collect(Collectors.toList());
    }

    @Transactional
    public Map<String, Object> upsertCourseAsTeacher(Long teacherId, CourseUpsertRequest req) {
        Course c;
        if (req.getId() != null) {
            c = courseRepository.findById(req.getId()).orElseThrow(() -> new RuntimeException("课程不存在"));
            if (!teacherId.equals(c.getTeacherId())) throw new RuntimeException("无权限");
            // 已发布课程被编辑后，进入待审核
            if (c.getStatus() == Course.Status.published) {
                c.setStatus(Course.Status.pending);
            }
        } else {
            c = new Course();
            c.setTeacherId(teacherId);
            c.setStatus(Course.Status.draft);
        }
        if (req.getTitle() != null) c.setTitle(req.getTitle());
        c.setDescription(req.getDescription());
        c.setCover(req.getCover());
        c.setCategory(req.getCategory());
        if (req.getPrice() != null) c.setPrice(req.getPrice());
        Course saved = courseRepository.save(c);
        return toCourseMap(saved);
    }

    @Transactional
    public void submitCourseForReview(Long teacherId, Long courseId) {
        Course c = courseRepository.findById(courseId).orElseThrow(() -> new RuntimeException("课程不存在"));
        if (!teacherId.equals(c.getTeacherId())) throw new RuntimeException("无权限");
        c.setStatus(Course.Status.pending);
        courseRepository.save(c);
    }

    @Transactional
    public void approveCourse(Long courseId) {
        Course c = courseRepository.findById(courseId).orElseThrow(() -> new RuntimeException("课程不存在"));
        c.setStatus(Course.Status.published);
        courseRepository.save(c);
    }

    @Transactional
    public void rejectCourse(Long courseId) {
        Course c = courseRepository.findById(courseId).orElseThrow(() -> new RuntimeException("课程不存在"));
        c.setStatus(Course.Status.rejected);
        courseRepository.save(c);
    }

    @Transactional
    public Map<String, Object> upsertChapterAsTeacher(Long teacherId, ChapterUpsertRequest req) {
        if (req.getCourseId() == null) throw new RuntimeException("courseId 不能为空");
        Course c = courseRepository.findById(req.getCourseId()).orElseThrow(() -> new RuntimeException("课程不存在"));
        if (!teacherId.equals(c.getTeacherId())) throw new RuntimeException("无权限");

        Chapter ch;
        if (req.getId() != null) {
            ch = chapterRepository.findById(req.getId()).orElseThrow(() -> new RuntimeException("章节不存在"));
            if (!req.getCourseId().equals(ch.getCourseId())) throw new RuntimeException("参数错误");
        } else {
            ch = new Chapter();
            ch.setCourseId(req.getCourseId());
        }

        ch.setParentId(req.getParentId() != null ? req.getParentId() : 0L);
        ch.setTitle(req.getTitle() != null ? req.getTitle() : ch.getTitle());
        ch.setDescription(req.getDescription());
        ch.setOrderNum(req.getOrderNum() != null ? req.getOrderNum() : 0);
        ch.setVideoUrl(req.getVideoUrl());
        ch.setVideoDuration(req.getVideoDuration() != null ? req.getVideoDuration() : 0);
        ch.setIsFree(req.getIsFree() != null ? req.getIsFree() : 0);

        Chapter saved = chapterRepository.save(ch);

        // 更新课程汇总字段
        List<Chapter> all = chapterRepository.findByCourseIdOrderByOrderNumAsc(req.getCourseId());
        c.setTotalChapters(all.size());
        int totalDuration = all.stream().map(x -> x.getVideoDuration() != null ? x.getVideoDuration() : 0).reduce(0, Integer::sum);
        c.setTotalDuration(totalDuration);
        courseRepository.save(c);

        // 章节变更后，如果课程已发布，则进入待审核
        if (c.getStatus() == Course.Status.published) {
            c.setStatus(Course.Status.pending);
            courseRepository.save(c);
        }

        return toChapterMap(saved);
    }

    @Transactional
    public void deleteChapterAsTeacher(Long teacherId, Long chapterId) {
        Chapter ch = chapterRepository.findById(chapterId).orElseThrow(() -> new RuntimeException("章节不存在"));
        Course c = courseRepository.findById(ch.getCourseId()).orElseThrow(() -> new RuntimeException("课程不存在"));
        if (!teacherId.equals(c.getTeacherId())) throw new RuntimeException("无权限");
        chapterRepository.deleteById(chapterId);

        List<Chapter> all = chapterRepository.findByCourseIdOrderByOrderNumAsc(c.getId());
        c.setTotalChapters(all.size());
        int totalDuration = all.stream().map(x -> x.getVideoDuration() != null ? x.getVideoDuration() : 0).reduce(0, Integer::sum);
        c.setTotalDuration(totalDuration);
        if (c.getStatus() == Course.Status.published) c.setStatus(Course.Status.pending);
        courseRepository.save(c);
    }

    @Transactional
    public void enroll(Long userId, Long courseId) {
        if (enrollmentRepository.existsByUserIdAndCourseId(userId, courseId)) {
            return;
        }
        Course course = courseRepository.findById(courseId).orElseThrow(() -> new RuntimeException("课程不存在"));
        if (course.getStatus() != Course.Status.published) {
            throw new RuntimeException("课程未开放选课");
        }
        Enrollment e = new Enrollment();
        e.setUserId(userId);
        e.setCourseId(courseId);
        e.setProgress(0);
        enrollmentRepository.save(e);
        course.setStudentCount(course.getStudentCount() == null ? 1 : course.getStudentCount() + 1);
        courseRepository.save(course);
    }

    @Transactional
    public void unenroll(Long userId, Long courseId) {
        enrollmentRepository.findByUserIdAndCourseId(userId, courseId).ifPresent(enrollmentRepository::delete);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> myEnrollments(Long userId) {
        return enrollmentRepository.findByUserId(userId).stream()
            .map(en -> {
                Map<String, Object> m = new HashMap<>();
                m.put("courseId", en.getCourseId());
                m.put("progress", en.getProgress());
                m.put("lastStudyTime", en.getLastStudyTime());
                courseRepository.findById(en.getCourseId()).ifPresent(c -> m.put("courseTitle", c.getTitle()));
                return m;
            })
            .collect(Collectors.toList());
    }

    private Map<String, Object> toCourseMap(Course c) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", c.getId());
        m.put("title", c.getTitle());
        m.put("description", c.getDescription());
        m.put("cover", c.getCover());
        m.put("category", c.getCategory());
        m.put("teacherId", c.getTeacherId());
        m.put("status", c.getStatus() != null ? c.getStatus().name() : "draft");
        m.put("studentCount", c.getStudentCount() != null ? c.getStudentCount() : 0);
        m.put("totalChapters", c.getTotalChapters() != null ? c.getTotalChapters() : 0);
        m.put("totalDuration", c.getTotalDuration() != null ? c.getTotalDuration() : 0);
        m.put("price", c.getPrice() != null ? c.getPrice().doubleValue() : 0);
        return m;
    }

    private Map<String, Object> toChapterMap(Chapter ch) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", ch.getId());
        m.put("courseId", ch.getCourseId());
        m.put("parentId", ch.getParentId());
        m.put("title", ch.getTitle());
        m.put("description", ch.getDescription());
        m.put("orderNum", ch.getOrderNum());
        m.put("videoUrl", ch.getVideoUrl());
        m.put("videoDuration", ch.getVideoDuration());
        m.put("isFree", ch.getIsFree());
        return m;
    }
}
