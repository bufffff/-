package com.learning.dto;

import lombok.Data;

@Data
public class AdminUserUpdateRequest {
    private String realName;

    /**
     * 新角色：student / teacher / admin
     */
    private String role;

    /**
     * 新状态：1 正常，0 禁用
     */
    private Integer status;
}

