package com.ai.resume.service;

import com.ai.resume.common.BusinessException;
import com.ai.resume.common.ErrorCode;
import com.ai.resume.common.PageResult;
import com.ai.resume.dto.ApplyRequest;
import com.ai.resume.entity.ApplyRecord;
import com.ai.resume.entity.JdInfo;
import com.ai.resume.mapper.ApplyRecordMapper;
import com.ai.resume.mapper.JdInfoMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@RequiredArgsConstructor
public class ApplyService {

    private final ApplyRecordMapper applyRecordMapper;
    private final JdInfoMapper jdInfoMapper;

    public void apply(Long userId, ApplyRequest req) {
        JdInfo jd = jdInfoMapper.selectById(req.getJdId());
        if (jd == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "岗位不存在");
        }
        ApplyRecord record = new ApplyRecord();
        record.setUserId(userId);
        record.setJdId(req.getJdId());
        record.setResumeId(req.getResumeId());
        record.setApplyChannel(req.getApplyChannel());
        record.setStatus(0);
        applyRecordMapper.insert(record);
    }

    public PageResult<Map<String, Object>> list(Long userId, long pageNum, long pageSize) {
        Page<ApplyRecord> page = applyRecordMapper.selectPage(new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<ApplyRecord>().eq(ApplyRecord::getUserId, userId)
                        .orderByDesc(ApplyRecord::getCreateTime));
        List<Long> jdIds = page.getRecords().stream().map(ApplyRecord::getJdId).distinct().toList();
        Map<Long, JdInfo> jdMap = new HashMap<>();
        if (!jdIds.isEmpty()) {
            jdInfoMapper.selectBatchIds(jdIds).forEach(jd -> jdMap.put(jd.getId(), jd));
        }
        List<Map<String, Object>> list = new ArrayList<>();
        for (ApplyRecord r : page.getRecords()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", r.getId());
            item.put("jdId", r.getJdId());
            item.put("resumeId", r.getResumeId());
            item.put("status", r.getStatus());
            item.put("createTime", r.getCreateTime());
            JdInfo jd = jdMap.get(r.getJdId());
            item.put("jdTitle", jd == null ? null : jd.getJdTitle());
            item.put("companyName", jd == null ? null : jd.getCompanyName());
            item.put("industry", jd == null ? null : jd.getIndustry());
            list.add(item);
        }
        return PageResult.of(list, page.getTotal(), pageNum, pageSize);
    }

    public void delete(Long userId, Long id) {
        ApplyRecord r = applyRecordMapper.selectById(id);
        if (r == null || !r.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "投递记录不存在");
        }
        applyRecordMapper.deleteById(id);
    }
}
