package com.ai.resume.service;

import com.ai.resume.entity.Notice;
import com.ai.resume.mapper.NoticeMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NoticeService {

    private final NoticeMapper noticeMapper;

    public List<Notice> list(String type) {
        return noticeMapper.selectList(new LambdaQueryWrapper<Notice>()
                .eq(Notice::getStatus, 1)
                .eq(type != null && !type.isBlank(), Notice::getType, type)
                .orderByDesc(Notice::getPublishTime));
    }
}
