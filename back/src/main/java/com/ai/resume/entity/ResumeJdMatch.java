package com.ai.resume.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("resume_jd_match")
public class ResumeJdMatch {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long resumeId;
    private Long jdId;
    private Long userId;
    private Integer matchScore;
    private String matchDetail;
    private LocalDateTime matchTime;
    @TableLogic
    private Integer isDeleted;
}
