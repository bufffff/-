package com.learning.repository;

import com.learning.entity.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CourseRepository extends JpaRepository<Course, Long> {

    List<Course> findByStatus(Course.Status status);

    List<Course> findByTeacherId(Long teacherId);

    List<Course> findByTeacherIdAndStatus(Long teacherId, Course.Status status);
}

