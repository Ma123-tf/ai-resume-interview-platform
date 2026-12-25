package com.ai.resume.service;

import com.ai.resume.common.BusinessException;
import com.ai.resume.common.ErrorCode;
import com.ai.resume.entity.MemberUsageRecord;
import com.ai.resume.entity.User;
import com.ai.resume.mapper.MemberUsageRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 免费额度与会员校验
 */
@Service
@RequiredArgsConstructor
public class QuotaService {

    private final StringRedisTemplate stringRedisTemplate;
    private final MemberUsageRecordMapper usageRecordMapper;

    public boolean isVip(User user) {
        return user.getMemberStatus() != null && user.getMemberStatus() == 1
                && (user.getMemberExpireTime() == null || user.getMemberExpireTime().isAfter(LocalDateTime.now()));
    }

    /**
     * 校验并消耗免费额度（会员不限次）。bizType: resume / interview
     */
    public void checkAndConsume(User user, String bizType, Long bizId) {
        boolean vip = isVip(user);
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));

        if (!vip) {
            int limit = "resume".equals(bizType)
                    ? (user.getFreeResumeDaily() == null ? 1 : user.getFreeResumeDaily())
                    : (user.getFreeInterviewDaily() == null ? 2 : user.getFreeInterviewDaily());
            String key = "limit:" + bizType + ":" + user.getId() + ":" + date;
            Long used = stringRedisTemplate.opsForValue().increment(key);
            if (used != null && used == 1) {
                stringRedisTemplate.expire(key, Duration.ofDays(1));
            }
            if (used != null && used > limit) {
                stringRedisTemplate.opsForValue().decrement(key);
                throw new BusinessException(ErrorCode.FORBIDDEN, "今日免费次数已用完，开通会员可继续使用");
            }
        }

        MemberUsageRecord record = new MemberUsageRecord();
        record.setUserId(user.getId());
        record.setBizType(bizType);
        record.setBizId(bizId);
        record.setIsMember(vip ? 1 : 0);
        record.setQuotaDate(date);
        usageRecordMapper.insert(record);
    }
}
