package com.learning.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AdminUserCreateRequest {

    @NotBlank
    private String username;

    @NotBlank
    private String password;

    private String realName;

    /**
     * 角色：student / teacher / admin
     */
    private String role;

    /**
     * 状态：1 正常，0 禁用
     */
    private Integer status;
}

