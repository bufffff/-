package com.learning.repository;

import com.learning.entity.ExamRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExamRecordRepository extends JpaRepository<ExamRecord, Long> {

    List<ExamRecord> findByUserIdOrderBySubmittedAtDesc(Long userId);

    List<ExamRecord> findByUserIdAndExamId(Long userId, Long examId);

    List<ExamRecord> findByExamId(Long examId);
}

