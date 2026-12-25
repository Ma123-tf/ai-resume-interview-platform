package com.ai.resume.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("interview_dimension")
public class InterviewDimension {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String interviewType;
    private String dimensionName;
    private BigDecimal weight;
    private String description;
    private Integer sort;
    private Integer enableFlag;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer isDeleted;
}
