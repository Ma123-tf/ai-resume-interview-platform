package com.ai.resume.security;

import java.lang.annotation.*;

/**
 * 标记接口必须为会员（拦截器校验 member_status，非会员返回 403）
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequireVip {
}
