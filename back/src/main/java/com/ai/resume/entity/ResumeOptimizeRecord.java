package com.ai.resume.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("resume_optimize_record")
public class ResumeOptimizeRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long resumeId;
    private Long resumeVersionId;
    private String targetJob;
    private Long jdId;
    private String promptText;
    private String aiResponse;
    private Integer inputTokens;
    private Integer outputTokens;
    private BigDecimal costAmount;
    private Integer status;
    private String errorMsg;
    private Integer durationMs;
    private LocalDateTime createTime;
    @TableLogic
    private Integer isDeleted;
}
