package com.ai.resume.security;

import com.ai.resume.common.ErrorCode;
import com.ai.resume.entity.User;
import com.ai.resume.mapper.UserMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * 登录拦截器：校验 token、黑名单、会员权限
 */
@Component
@RequiredArgsConstructor
public class TokenInterceptor implements HandlerInterceptor {

    private static final String TOKEN_BLACK_PREFIX = "token_black:";

    private final JwtUtil jwtUtil;
    private final StringRedisTemplate stringRedisTemplate;
    private final UserMapper userMapper;

    /** 白名单：无需登录 */
    private static final Set<String> WHITE_LIST = Set.of(
            "/api/user/register",
            "/api/user/login",
            "/api/user/token/refresh",
            "/api/member/order/callback",
            "/api/member/plan/list",
            "/api/question/category",
            "/api/question/list",
            "/api/question/hot",
            "/api/banner/list",
            "/api/notice/list",
            "/api/template/list",
            "/api/jd/list",
            "/api/jd/hot"
    );

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String path = request.getRequestURI();
        if (isWhiteListed(path)) {
            return true;
        }

        String token = resolveToken(request);
        if (token == null || token.isEmpty()) {
            throw new com.ai.resume.common.BusinessException(ErrorCode.UNAUTHORIZED, "未登录，请先登录");
        }

        // 黑名单校验
        if (Boolean.TRUE.equals(stringRedisTemplate.hasKey(TOKEN_BLACK_PREFIX + token))) {
            throw new com.ai.resume.common.BusinessException(ErrorCode.UNAUTHORIZED, "登录已失效，请重新登录");
        }

        Long userId = jwtUtil.getUserId(token);
        if (userId == null) {
            throw new com.ai.resume.common.BusinessException(ErrorCode.UNAUTHORIZED, "登录已过期，请重新登录");
        }

        User user = userMapper.selectById(userId);
        if (user == null || user.getUserStatus() != null && user.getUserStatus() == 2) {
            throw new com.ai.resume.common.BusinessException(ErrorCode.UNAUTHORIZED, "账号已被禁用或不存在");
        }

        LoginUser loginUser = new LoginUser(user.getId(), user.getUsername(), user.getNickname(),
                user.getMemberStatus(), user.getRole());
        UserContext.set(loginUser);

        // 会员权限校验
        if (handler instanceof HandlerMethod hm) {
            boolean requireVip = hm.hasMethodAnnotation(RequireVip.class)
                    || hm.getBeanType().isAnnotationPresent(RequireVip.class);
            if (requireVip && !isVip(user)) {
                throw new com.ai.resume.common.BusinessException(ErrorCode.FORBIDDEN, "该功能为会员专属，请先开通会员");
            }
            boolean requireAdmin = hm.hasMethodAnnotation(RequireAdmin.class)
                    || hm.getBeanType().isAnnotationPresent(RequireAdmin.class);
            if (requireAdmin && (user.getRole() == null || user.getRole() != 0)) {
                throw new com.ai.resume.common.BusinessException(ErrorCode.FORBIDDEN, "无权限访问");
            }
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }

    private boolean isVip(User user) {
        if (user.getMemberStatus() == null || user.getMemberStatus() != 1) {
            return false;
        }
        return user.getMemberExpireTime() == null || user.getMemberExpireTime().isAfter(LocalDateTime.now());
    }

    private boolean isWhiteListed(String path) {
        if (WHITE_LIST.contains(path)) {
            return true;
        }
        // /api/question/{id} 详情公开
        if (path.matches("/api/question/\\d+")) {
            return true;
        }
        // /api/jd/{id} 详情公开
        return path.matches("/api/jd/\\d+");
    }

    private String resolveToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        return null;
    }
}
