package com.ai.resume.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("member_plan")
public class MemberPlan {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String planName;
    private String planCode;
    private Integer planMonth;
    private BigDecimal price;
    private BigDecimal originalPrice;
    private Integer resumeLimit;
    private Integer interviewLimit;
    private Integer exportLimit;
    private Integer enableFlag;
    private Integer sort;
    private String description;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer isDeleted;
}
