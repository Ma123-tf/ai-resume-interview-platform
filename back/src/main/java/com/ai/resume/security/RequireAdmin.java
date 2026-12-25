package com.ai.resume.security;

import java.lang.annotation.*;

/**
 * 标记接口必须为管理员（role=0）
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequireAdmin {
}
