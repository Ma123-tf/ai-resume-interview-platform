package com.ai.resume.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class OrderCreateRequest {
    @NotNull(message = "套餐id不能为空")
    private Long planId;
}
