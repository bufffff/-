package com.learning.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class CourseUpsertRequest {
    private Long id;
    private String title;
    private String description;
    private String cover;
    private String category;
    private BigDecimal price;
}

