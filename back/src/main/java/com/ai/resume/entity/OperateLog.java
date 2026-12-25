package com.ai.resume.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("operate_log")
public class OperateLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long adminId;
    private String module;
    private String operation;
    private String method;
    private String requestUrl;
    private String requestParams;
    private String ip;
    private Integer status;
    private String errorMsg;
    private Integer durationMs;
    private LocalDateTime createTime;
    @TableLogic
    private Integer isDeleted;
}
