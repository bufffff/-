package com.learning.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginResponse {

    private String token;
    private UserDto user;

    public static LoginResponse of(String token, UserDto user) {
        return new LoginResponse(token, user);
    }
}
