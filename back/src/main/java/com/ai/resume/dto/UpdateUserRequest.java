package com.ai.resume.dto;

import lombok.Data;

@Data
public class UpdateUserRequest {
    private String nickname;
    private String avatar;
    private String phone;
    private String email;
    private Integer gender;
}
