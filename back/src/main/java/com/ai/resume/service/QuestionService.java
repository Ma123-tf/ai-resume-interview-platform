package com.ai.resume.service;

import com.ai.resume.common.BusinessException;
import com.ai.resume.common.ErrorCode;
import com.ai.resume.common.PageResult;
import com.ai.resume.entity.QuestionBank;
import com.ai.resume.mapper.QuestionBankMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@RequiredArgsConstructor
public class QuestionService {

    private final QuestionBankMapper questionBankMapper;

    public List<Map<String, Object>> category() {
        QueryWrapper<QuestionBank> qw = new QueryWrapper<>();
        qw.select("DISTINCT industry, job_title");
        qw.orderByAsc("industry");
        List<Map<String, Object>> maps = questionBankMapper.selectMaps(qw);
        Map<String, LinkedHashSet<String>> grouped = new LinkedHashMap<>();
        for (Map<String, Object> m : maps) {
            String industry = String.valueOf(m.get("industry"));
            Object jobTitle = m.get("job_title");
            if (jobTitle != null) {
                grouped.computeIfAbsent(industry, k -> new LinkedHashSet<>()).add(String.valueOf(jobTitle));
            }
        }
        List<Map<String, Object>> result = new ArrayList<>();
        grouped.forEach((industry, titles) -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("industry", industry);
            item.put("jobTitles", new ArrayList<>(titles));
            result.add(item);
        });
        return result;
    }

    public PageResult<QuestionBank> list(String industry, String jobTitle, Integer difficulty,
                                         String questionType, long pageNum, long pageSize) {
        LambdaQueryWrapper<QuestionBank> qw = new LambdaQueryWrapper<>();
        qw.eq(industry != null && !industry.isBlank(), QuestionBank::getIndustry, industry)
                .eq(jobTitle != null && !jobTitle.isBlank(), QuestionBank::getJobTitle, jobTitle)
                .eq(difficulty != null, QuestionBank::getDifficulty, difficulty)
                .eq(questionType != null && !questionType.isBlank(), QuestionBank::getQuestionType, questionType)
                .orderByDesc(QuestionBank::getHotFlag)
                .orderByAsc(QuestionBank::getId);
        Page<QuestionBank> page = questionBankMapper.selectPage(new Page<>(pageNum, pageSize), qw);
        // 列表不返回参考答案
        page.getRecords().forEach(q -> {
            q.setAnswer(null);
            q.setAnswerTips(null);
        });
        return PageResult.of(page);
    }

    public List<QuestionBank> hot(int limit) {
        return questionBankMapper.selectList(new LambdaQueryWrapper<QuestionBank>()
                .eq(QuestionBank::getHotFlag, 1).orderByDesc(QuestionBank::getId).last("LIMIT " + limit));
    }

    public QuestionBank detail(Long id) {
        QuestionBank q = questionBankMapper.selectById(id);
        if (q == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "题目不存在");
        }
        return q;
    }
}
