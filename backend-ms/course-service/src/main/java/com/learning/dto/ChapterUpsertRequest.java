package com.learning.dto;

import lombok.Data;

@Data
public class ChapterUpsertRequest {
    private Long id;
    private Long courseId;
    private Long parentId;
    private String title;
    private String description;
    private Integer orderNum;
    private String videoUrl;
    private Integer videoDuration;
    private Integer isFree;
}

