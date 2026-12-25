package com.ai.resume.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ResumeCreateRequest {
    @NotBlank(message = "简历名称不能为空")
    private String resumeName;
    private String originalFileUrl;
    private String resumeText;
    private String jdContent;
    private Long jdId;
    private Long templateId;
}
