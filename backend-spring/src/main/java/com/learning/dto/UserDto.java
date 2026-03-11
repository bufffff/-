package com.learning.dto;

import com.learning.entity.User;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class UserDto {

    private Long id;
    private String username;
    private String email;
    private String realName;
    private String role;
    private String avatar;

    public static UserDto fromEntity(User user) {
        if (user == null) return null;
        UserDto dto = new UserDto();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setEmail(user.getEmail());
        dto.setRealName(user.getRealName());
        dto.setRole(user.getRole() != null ? user.getRole().name() : "student");
        dto.setAvatar(user.getAvatar());
        return dto;
    }
}
