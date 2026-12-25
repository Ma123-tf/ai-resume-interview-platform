package com.ai.resume.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ApplyRequest {
    @NotNull(message = "岗位id不能为空")
    private Long jdId;
    private Long resumeId;
    private String applyChannel;
}
