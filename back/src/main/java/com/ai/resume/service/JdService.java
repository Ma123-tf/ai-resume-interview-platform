package com.ai.resume.service;

import com.ai.resume.common.BusinessException;
import com.ai.resume.common.ErrorCode;
import com.ai.resume.common.PageResult;
import com.ai.resume.entity.JdInfo;
import com.ai.resume.mapper.JdInfoMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class JdService {

    private final JdInfoMapper jdInfoMapper;

    public PageResult<JdInfo> list(String industry, String jobCategory, String keyword, long pageNum, long pageSize) {
        LambdaQueryWrapper<JdInfo> qw = new LambdaQueryWrapper<>();
        qw.eq(industry != null && !industry.isBlank(), JdInfo::getIndustry, industry)
                .eq(jobCategory != null && !jobCategory.isBlank(), JdInfo::getJobCategory, jobCategory)
                .and(keyword != null && !keyword.isBlank(), w -> w
                        .like(JdInfo::getJdTitle, keyword).or().like(JdInfo::getCompanyName, keyword))
                .orderByDesc(JdInfo::getHotScore)
                .orderByDesc(JdInfo::getId);
        Page<JdInfo> page = jdInfoMapper.selectPage(new Page<>(pageNum, pageSize), qw);
        return PageResult.of(page);
    }

    public List<JdInfo> hot(int limit) {
        return jdInfoMapper.selectList(new LambdaQueryWrapper<JdInfo>()
                .orderByDesc(JdInfo::getHotScore).last("LIMIT " + limit));
    }

    public JdInfo detail(Long id) {
        JdInfo jd = jdInfoMapper.selectById(id);
        if (jd == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "岗位不存在");
        }
        return jd;
    }
}
