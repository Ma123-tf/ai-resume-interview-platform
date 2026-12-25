package com.ai.resume.service;

import com.ai.resume.common.PageResult;
import com.ai.resume.dto.FeedbackRequest;
import com.ai.resume.entity.UserFeedback;
import com.ai.resume.mapper.UserFeedbackMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class FeedbackService {

    private final UserFeedbackMapper feedbackMapper;

    public void create(Long userId, FeedbackRequest req) {
        UserFeedback feedback = new UserFeedback();
        feedback.setUserId(userId);
        feedback.setFeedbackType(req.getFeedbackType());
        feedback.setContent(req.getContent());
        feedback.setContact(req.getContact());
        feedback.setImages(req.getImages());
        feedback.setStatus(0);
        feedbackMapper.insert(feedback);
    }

    public PageResult<UserFeedback> myList(Long userId, long pageNum, long pageSize) {
        Page<UserFeedback> page = feedbackMapper.selectPage(new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<UserFeedback>().eq(UserFeedback::getUserId, userId)
                        .orderByDesc(UserFeedback::getCreateTime));
        return PageResult.of(page);
    }
}
