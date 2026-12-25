package com.ai.resume.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("jd_info")
public class JdInfo {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String jdTitle;
    private String companyName;
    private String industry;
    private String jobCategory;
    private String jobCity;
    private Integer salaryMin;
    private Integer salaryMax;
    private String jdContent;
    private String requiredSkills;
    private Integer hotScore;
    private String source;
    private LocalDateTime publishTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer isDeleted;
}
