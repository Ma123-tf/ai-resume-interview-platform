package com.ai.resume.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("interview_session")
public class InterviewSession {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long resumeId;
    private Long jdId;
    /** 面试关联的岗位JD原文（可选，用于让提问与复盘更贴合岗位） */
    private String jdContent;
    private String jobTitle;
    private String interviewType;
    private Integer difficulty;
    private Integer status;
    private Integer questionCount;
    private Integer maxQuestion;
    private Integer totalScore;
    private String reviewReport;
    private String aiModel;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer isDeleted;
}
