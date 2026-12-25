package com.ai.resume.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("interview_question_score")
public class InterviewQuestionScore {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long sessionId;
    private Long messageId;
    private String question;
    private String userAnswer;
    private Integer score;
    private String aiComment;
    private String improveTip;
    private LocalDateTime createTime;
    @TableLogic
    private Integer isDeleted;
}
