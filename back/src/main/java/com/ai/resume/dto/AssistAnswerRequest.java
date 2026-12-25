package com.ai.resume.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AssistAnswerRequest {
    @NotBlank(message = "面试官问题不能为空")
    private String question;
    private Long resumeId;
    private String jobTitle;
    private String interviewType;
}
