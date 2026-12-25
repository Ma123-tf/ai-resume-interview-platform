package com.ai.resume.service;

import com.ai.resume.common.BusinessException;
import com.ai.resume.common.ErrorCode;
import com.ai.resume.common.PageResult;
import com.ai.resume.entity.*;
import com.ai.resume.mapper.*;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserMapper userMapper;
    private final ResumeMapper resumeMapper;
    private final InterviewSessionMapper interviewSessionMapper;
    private final MemberOrderMapper memberOrderMapper;
    private final QuestionBankMapper questionBankMapper;
    private final JdInfoMapper jdInfoMapper;
    private final NoticeMapper noticeMapper;
    private final BannerMapper bannerMapper;
    private final UserFeedbackMapper feedbackMapper;
    private final OperateLogMapper operateLogMapper;

    public Map<String, Object> dashboard() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("userCount", userMapper.selectCount(null));
        result.put("resumeCount", resumeMapper.selectCount(null));
        result.put("interviewCount", interviewSessionMapper.selectCount(null));
        result.put("orderCount", memberOrderMapper.selectCount(new LambdaQueryWrapper<MemberOrder>()
                .eq(MemberOrder::getPayStatus, 1)));
        result.put("feedbackCount", feedbackMapper.selectCount(new LambdaQueryWrapper<UserFeedback>()
                .eq(UserFeedback::getStatus, 0)));

        QueryWrapper<MemberOrder> qw = new QueryWrapper<>();
        qw.select("COALESCE(SUM(pay_amount),0) AS revenue");
        qw.eq("pay_status", 1);
        List<Map<String, Object>> maps = memberOrderMapper.selectMaps(qw);
        BigDecimal revenue = BigDecimal.ZERO;
        if (!maps.isEmpty() && maps.get(0).get("revenue") != null) {
            revenue = new BigDecimal(maps.get(0).get("revenue").toString());
        }
        result.put("revenue", revenue);
        return result;
    }

    /**
     * 后台订单列表：支持订单号/用户名搜索、支付状态、创建时间范围，并返回当前筛选条件下的汇总
     */
    public Map<String, Object> orderPage(long pageNum, long pageSize, String keyword,
                                         Integer payStatus, String startDate, String endDate) {
        QueryWrapper<MemberOrder> qw = buildOrderWrapper(keyword, payStatus, startDate, endDate);
        qw.orderByDesc("id");
        Page<MemberOrder> page = memberOrderMapper.selectPage(new Page<>(pageNum, pageSize), qw);

        List<Long> userIds = page.getRecords().stream().map(MemberOrder::getUserId).distinct().toList();
        Map<Long, User> userMap = userIds.isEmpty() ? Map.of()
                : userMapper.selectBatchIds(userIds).stream().collect(
                        java.util.stream.Collectors.toMap(User::getId, u -> u));

        List<Map<String, Object>> items = new java.util.ArrayList<>();
        for (MemberOrder o : page.getRecords()) {
            User u = userMap.get(o.getUserId());
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", o.getId());
            item.put("orderNo", o.getOrderNo());
            item.put("userId", o.getUserId());
            item.put("username", u == null ? "-" : u.getUsername());
            item.put("nickname", u == null ? "已注销用户" : u.getNickname());
            item.put("planName", o.getPlanName());
            item.put("memberMonth", o.getMemberMonth());
            item.put("payAmount", o.getPayAmount());
            item.put("discountAmount", o.getDiscountAmount());
            item.put("payStatus", o.getPayStatus());
            item.put("payType", o.getPayType());
            item.put("payTime", o.getPayTime());
            item.put("createTime", o.getCreateTime());
            item.put("memberExpireTime", o.getMemberExpireTime());
            item.put("channelOrderNo", o.getChannelOrderNo());
            items.add(item);
        }

        // 汇总：与列表同一套筛选条件，但不受分页影响
        QueryWrapper<MemberOrder> sumQw = buildOrderWrapper(keyword, payStatus, startDate, endDate);
        sumQw.select("COUNT(*) AS cnt",
                "COALESCE(SUM(CASE WHEN pay_status = 1 THEN 1 ELSE 0 END), 0) AS paid_cnt",
                "COALESCE(SUM(CASE WHEN pay_status = 1 THEN pay_amount ELSE 0 END), 0) AS paid_amount");
        List<Map<String, Object>> sums = memberOrderMapper.selectMaps(sumQw);
        Map<String, Object> summary = new LinkedHashMap<>();
        Map<String, Object> row = sums.isEmpty() ? Map.of() : sums.get(0);
        summary.put("count", row.get("cnt") == null ? 0 : row.get("cnt"));
        summary.put("paidCount", row.get("paid_cnt") == null ? 0 : row.get("paid_cnt"));
        summary.put("paidAmount", row.get("paid_amount") == null ? BigDecimal.ZERO : row.get("paid_amount"));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("list", items);
        result.put("total", page.getTotal());
        result.put("pages", page.getPages());
        result.put("pageNum", pageNum);
        result.put("pageSize", pageSize);
        result.put("summary", summary);
        return result;
    }

    private QueryWrapper<MemberOrder> buildOrderWrapper(String keyword, Integer payStatus,
                                                        String startDate, String endDate) {
        QueryWrapper<MemberOrder> qw = new QueryWrapper<>();
        if (payStatus != null) {
            qw.eq("pay_status", payStatus);
        }
        if (startDate != null && !startDate.isBlank()) {
            qw.ge("create_time", startDate.trim() + " 00:00:00");
        }
        if (endDate != null && !endDate.isBlank()) {
            qw.le("create_time", endDate.trim() + " 23:59:59");
        }
        if (keyword != null && !keyword.isBlank()) {
            String kw = keyword.trim();
            List<Long> matchedUserIds = userMapper.selectList(new LambdaQueryWrapper<User>()
                            .and(w -> w.like(User::getUsername, kw).or().like(User::getNickname, kw)))
                    .stream().map(User::getId).toList();
            qw.and(w -> {
                w.like("order_no", kw);
                if (!matchedUserIds.isEmpty()) {
                    w.or().in("user_id", matchedUserIds);
                }
            });
        }
        return qw;
    }

    public PageResult<User> userPage(long pageNum, long pageSize, String keyword) {
        LambdaQueryWrapper<User> qw = new LambdaQueryWrapper<>();
        qw.and(keyword != null && !keyword.isBlank(), w -> w
                .like(User::getUsername, keyword).or().like(User::getNickname, keyword))
                .orderByDesc(User::getCreateTime);
        Page<User> page = userMapper.selectPage(new Page<>(pageNum, pageSize), qw);
        page.getRecords().forEach(u -> u.setPassword(null));
        return PageResult.of(page);
    }

    public void updateUserStatus(Long userId, Integer status) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        user.setUserStatus(status);
        userMapper.updateById(user);
    }

    public PageResult<QuestionBank> questionPage(long pageNum, long pageSize, String keyword) {
        LambdaQueryWrapper<QuestionBank> qw = new LambdaQueryWrapper<>();
        qw.like(keyword != null && !keyword.isBlank(), QuestionBank::getQuestion, keyword)
                .orderByDesc(QuestionBank::getId);
        return PageResult.of(questionBankMapper.selectPage(new Page<>(pageNum, pageSize), qw));
    }

    public void saveQuestion(QuestionBank question) {
        if (question.getId() == null) {
            questionBankMapper.insert(question);
        } else {
            questionBankMapper.updateById(question);
        }
    }

    public void deleteQuestion(Long id) {
        questionBankMapper.deleteById(id);
    }

    public PageResult<JdInfo> jdPage(long pageNum, long pageSize, String keyword) {
        LambdaQueryWrapper<JdInfo> qw = new LambdaQueryWrapper<>();
        qw.like(keyword != null && !keyword.isBlank(), JdInfo::getJdTitle, keyword)
                .orderByDesc(JdInfo::getId);
        return PageResult.of(jdInfoMapper.selectPage(new Page<>(pageNum, pageSize), qw));
    }

    public void saveJd(JdInfo jd) {
        if (jd.getPublishTime() == null) {
            jd.setPublishTime(LocalDateTime.now());
        }
        if (jd.getId() == null) {
            jdInfoMapper.insert(jd);
        } else {
            jdInfoMapper.updateById(jd);
        }
    }

    public void deleteJd(Long id) {
        jdInfoMapper.deleteById(id);
    }

    public PageResult<Notice> noticePage(long pageNum, long pageSize) {
        return PageResult.of(noticeMapper.selectPage(new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<Notice>().orderByDesc(Notice::getId)));
    }

    public void saveNotice(Notice notice) {
        if (notice.getPublishTime() == null) {
            notice.setPublishTime(LocalDateTime.now());
        }
        if (notice.getId() == null) {
            noticeMapper.insert(notice);
        } else {
            noticeMapper.updateById(notice);
        }
    }

    public void deleteNotice(Long id) {
        noticeMapper.deleteById(id);
    }

    public PageResult<Banner> bannerPage(long pageNum, long pageSize) {
        return PageResult.of(bannerMapper.selectPage(new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<Banner>().orderByDesc(Banner::getId)));
    }

    public void saveBanner(Banner banner) {
        if (banner.getId() == null) {
            bannerMapper.insert(banner);
        } else {
            bannerMapper.updateById(banner);
        }
    }

    public void deleteBanner(Long id) {
        bannerMapper.deleteById(id);
    }

    public PageResult<UserFeedback> feedbackPage(long pageNum, long pageSize, Integer status) {
        return PageResult.of(feedbackMapper.selectPage(new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<UserFeedback>()
                        .eq(status != null, UserFeedback::getStatus, status)
                        .orderByDesc(UserFeedback::getId)));
    }

    public void replyFeedback(Long id, String reply) {
        UserFeedback feedback = feedbackMapper.selectById(id);
        if (feedback == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "反馈不存在");
        }
        feedback.setReply(reply);
        feedback.setStatus(2);
        feedback.setHandleTime(LocalDateTime.now());
        feedbackMapper.updateById(feedback);
    }

    public PageResult<OperateLog> logPage(long pageNum, long pageSize) {
        return PageResult.of(operateLogMapper.selectPage(new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<OperateLog>().orderByDesc(OperateLog::getId)));
    }
}
