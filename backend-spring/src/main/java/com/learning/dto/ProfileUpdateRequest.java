package com.learning.dto;

import lombok.Data;

/**
 * 个人资料更新请求：目前支持修改姓名与头像
 */
@Data
public class ProfileUpdateRequest {

    /**
     * 显示名称：前端会映射到 real_name
     */
    private String name;

    /**
     * 头像地址（URL）
     */
    private String avatar;
}

