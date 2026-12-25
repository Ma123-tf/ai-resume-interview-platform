package com.ai.resume.security;

import com.ai.resume.common.BusinessException;
import com.ai.resume.common.ErrorCode;

/**
 * 登录用户上下文（ThreadLocal）
 */
public class UserContext {

    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    public static void set(LoginUser user) {
        HOLDER.set(user);
    }

    public static LoginUser get() {
        return HOLDER.get();
    }

    public static Long getUserId() {
        LoginUser user = HOLDER.get();
        if (user == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "未登录或登录已过期");
        }
        return user.getId();
    }

    public static void clear() {
        HOLDER.remove();
    }
}
