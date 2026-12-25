package com.ai.resume.service;

import com.ai.resume.common.BusinessException;
import com.ai.resume.common.ErrorCode;
import com.ai.resume.config.PlatformProperties;
import com.ai.resume.dto.LoginRequest;
import com.ai.resume.dto.PasswordRequest;
import com.ai.resume.dto.RegisterRequest;
import com.ai.resume.dto.UpdateUserRequest;
import com.ai.resume.entity.User;
import com.ai.resume.mapper.UserMapper;
import com.ai.resume.security.JwtUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class UserService {

    private static final String REFRESH_PREFIX = "refresh_token:";
    private static final String BLACK_PREFIX = "token_black:";
    private static final String FAIL_PREFIX = "login_fail:";

    private final UserMapper userMapper;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder passwordEncoder;
    private final StringRedisTemplate stringRedisTemplate;
    private final PlatformProperties props;

    public User register(RegisterRequest req) {
        Long count = userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, req.getUsername()));
        if (count != null && count > 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "用户名已被注册");
        }
        User user = new User();
        user.setUsername(req.getUsername());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setNickname(req.getNickname() == null || req.getNickname().isBlank() ? req.getUsername() : req.getNickname());
        user.setRole(1);
        user.setMemberStatus(0);
        user.setUserStatus(1);
        user.setFreeResumeDaily(1);
        user.setFreeInterviewDaily(2);
        user.setRegisterSource("web");
        userMapper.insert(user);
        user.setPassword(null);
        return user;
    }

    public Map<String, Object> login(LoginRequest req, String ip) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, req.getUsername()));
        if (user == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "用户名或密码错误");
        }
        // 登录失败锁定检查
        String failKey = FAIL_PREFIX + req.getUsername();
        String failCount = stringRedisTemplate.opsForValue().get(failKey);
        if (failCount != null && Integer.parseInt(failCount) >= 5) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "登录失败次数过多，请15分钟后再试");
        }
        if (user.getUserStatus() != null && user.getUserStatus() == 2) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "账号已被禁用");
        }
        if (!passwordEncoder.matches(req.getPassword(), user.getPassword())) {
            Long c = stringRedisTemplate.opsForValue().increment(failKey);
            stringRedisTemplate.expire(failKey, 15, TimeUnit.MINUTES);
            int left = 5 - (c == null ? 1 : c.intValue());
            throw new BusinessException(ErrorCode.BAD_REQUEST, left > 0 ? "用户名或密码错误，还可尝试" + left + "次" : "登录失败次数过多，请15分钟后再试");
        }

        stringRedisTemplate.delete(failKey);
        user.setLastLoginTime(LocalDateTime.now());
        user.setLastLoginIp(ip);
        userMapper.updateById(user);

        return buildTokenResult(user);
    }

    public Map<String, Object> refresh(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "登录已过期，请重新登录");
        }
        String userIdStr = stringRedisTemplate.opsForValue().get(REFRESH_PREFIX + refreshToken);
        if (userIdStr == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "登录已过期，请重新登录");
        }
        User user = userMapper.selectById(Long.valueOf(userIdStr));
        if (user == null || (user.getUserStatus() != null && user.getUserStatus() == 2)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "账号已被禁用或不存在");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("accessToken", jwtUtil.generateAccessToken(user.getId(), user.getUsername()));
        return result;
    }

    public void logout(String accessToken, String refreshToken) {
        if (accessToken != null && !accessToken.isBlank()) {
            long remain = jwtUtil.getRemainMillis(accessToken);
            if (remain > 0) {
                stringRedisTemplate.opsForValue().set(BLACK_PREFIX + accessToken, "1", remain, TimeUnit.MILLISECONDS);
            }
        }
        if (refreshToken != null && !refreshToken.isBlank()) {
            stringRedisTemplate.delete(REFRESH_PREFIX + refreshToken);
        }
    }

    public User info(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        user.setPassword(null);
        return user;
    }

    public User updateInfo(Long userId, UpdateUserRequest req) {
        User user = userMapper.selectById(userId);
        if (req.getNickname() != null) {
            user.setNickname(req.getNickname());
        }
        if (req.getAvatar() != null) {
            user.setAvatar(req.getAvatar());
        }
        if (req.getPhone() != null) {
            user.setPhone(req.getPhone());
        }
        if (req.getEmail() != null) {
            user.setEmail(req.getEmail());
        }
        if (req.getGender() != null) {
            user.setGender(req.getGender());
        }
        userMapper.updateById(user);
        user.setPassword(null);
        return user;
    }

    public void updatePassword(Long userId, PasswordRequest req) {
        User user = userMapper.selectById(userId);
        if (!passwordEncoder.matches(req.getOldPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "旧密码错误");
        }
        user.setPassword(passwordEncoder.encode(req.getNewPassword()));
        userMapper.updateById(user);
        // 修改密码后强制下线：删除该用户全部 refresh token（无法精确枚举，故简化：黑名单当前 token 由前端登出处理）
    }

    private Map<String, Object> buildTokenResult(User user) {
        String accessToken = jwtUtil.generateAccessToken(user.getId(), user.getUsername());
        String refreshToken = UUID.randomUUID().toString().replace("-", "");
        stringRedisTemplate.opsForValue().set(REFRESH_PREFIX + refreshToken, String.valueOf(user.getId()),
                props.getJwt().getRefreshExpireDays(), TimeUnit.DAYS);

        user.setPassword(null);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("accessToken", accessToken);
        result.put("refreshToken", refreshToken);
        result.put("user", user);
        return result;
    }
}
