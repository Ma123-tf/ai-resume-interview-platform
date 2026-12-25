package com.ai.resume.service;

import com.ai.resume.entity.ResumeTemplate;
import com.ai.resume.mapper.ResumeTemplateMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TemplateService {

    private final ResumeTemplateMapper templateMapper;

    public List<ResumeTemplate> list() {
        return templateMapper.selectList(new LambdaQueryWrapper<ResumeTemplate>()
                .eq(ResumeTemplate::getEnableFlag, 1).orderByAsc(ResumeTemplate::getSort));
    }
}
