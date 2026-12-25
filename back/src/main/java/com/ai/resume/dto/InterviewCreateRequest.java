package com.ai.resume.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class InterviewCreateRequest {
    private Long resumeId;
    private Long jdId;
    /** 岗位JD原文（可选）；传了 jdId 时后端会自动从岗位库补齐 */
    private String jdContent;
    @NotBlank(message = "目标岗位不能为空")
    private String jobTitle;
    private String interviewType = "技术面";
    private Integer difficulty = 1;
    private Integer maxQuestion = 10;
}
