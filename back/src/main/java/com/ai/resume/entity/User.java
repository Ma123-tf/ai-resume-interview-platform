package com.ai.resume.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("user")
public class User {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String username;
    private String password;
    private String nickname;
    private String avatar;
    private String phone;
    private String email;
    private Integer gender;
    private Integer role;
    private Integer memberStatus;
    private Long memberPlanId;
    private LocalDateTime memberExpireTime;
    private Integer freeResumeDaily;
    private Integer freeInterviewDaily;
    private Integer userStatus;
    private LocalDateTime lastLoginTime;
    private String lastLoginIp;
    private String registerSource;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer isDeleted;
}
