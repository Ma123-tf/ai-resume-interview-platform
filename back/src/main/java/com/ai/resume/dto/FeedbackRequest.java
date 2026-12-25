package com.ai.resume.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class FeedbackRequest {
    private String feedbackType;
    @NotBlank(message = "反馈内容不能为空")
    private String content;
    private String contact;
    private String images;
}
