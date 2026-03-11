package com.learning.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@Entity
@Table(name = "exam_questions", indexes = {
    @Index(name = "idx_exam_id", columnList = "exam_id"),
    @Index(name = "idx_question_id", columnList = "question_id")
})
public class ExamQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "exam_id", nullable = false)
    private Long examId;

    @Column(name = "question_id", nullable = false)
    private Long questionId;

    @Column(name = "order_num")
    private Integer orderNum = 0;

    private Integer score = 10;
}

