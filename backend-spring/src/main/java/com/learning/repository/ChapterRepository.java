package com.learning.repository;

import com.learning.entity.Chapter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChapterRepository extends JpaRepository<Chapter, Long> {

    List<Chapter> findByCourseIdOrderByOrderNumAsc(Long courseId);

    List<Chapter> findByCourseIdAndParentIdOrderByOrderNumAsc(Long courseId, Long parentId);

    void deleteByCourseId(Long courseId);
}
