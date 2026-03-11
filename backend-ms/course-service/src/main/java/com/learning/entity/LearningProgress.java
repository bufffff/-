package com.learning.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@Entity
@Table(name = "learning_progress", indexes = {
    @Index(name = "idx_user_id", columnList = "user_id"),
    @Index(name = "idx_chapter_id", columnList = "chapter_id")
})
public class LearningProgress {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "chapter_id", nullable = false)
    private Long chapterId;

    private Integer progress = 0;

    @Column(name = "last_position")
    private Integer lastPosition = 0;

    @Column(name = "is_completed")
    private Integer isCompleted = 0;

    @Column(name = "study_duration")
    private Integer studyDuration = 0;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    public void preUpdate() {
        updatedAt = LocalDateTime.now();
    }
}

