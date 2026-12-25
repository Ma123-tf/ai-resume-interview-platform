package com.ai.resume.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("resume_version")
public class ResumeVersion {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long resumeId;
    private Integer versionNo;
    private String versionName;
    private String content;
    private Integer matchScore;
    private Long matchJdId;
    private String source;
    private LocalDateTime createTime;
    @TableLogic
    private Integer isDeleted;
}
