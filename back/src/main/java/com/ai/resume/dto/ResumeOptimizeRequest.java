package com.ai.resume.dto;

import lombok.Data;

@Data
public class ResumeOptimizeRequest {
    private String targetJob;
    private String extraRequire;
    private Long jdId;
}
