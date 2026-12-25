package com.ai.resume.security;

import java.lang.annotation.*;

/**
 * 标记接口必须登录（默认所有非白名单接口均已要求登录，此注解用于文档说明与显式标记）
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequireLogin {
}
