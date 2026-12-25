package com.ai.resume.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ChatRequest {
    @NotBlank(message = "回答内容不能为空")
    private String userAnswer;
}
