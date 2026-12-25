package com.ai.resume.service;

import com.ai.resume.common.BusinessException;
import com.ai.resume.common.ErrorCode;
import com.ai.resume.common.PageResult;
import com.ai.resume.entity.Favorite;
import com.ai.resume.entity.JdInfo;
import com.ai.resume.mapper.FavoriteMapper;
import com.ai.resume.mapper.JdInfoMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FavoriteService {

    private final FavoriteMapper favoriteMapper;
    private final JdInfoMapper jdInfoMapper;

    public void add(Long userId, Long jdId) {
        if (jdInfoMapper.selectById(jdId) == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "岗位不存在");
        }
        Long count = favoriteMapper.selectCount(new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getUserId, userId).eq(Favorite::getJdId, jdId));
        if (count == null || count == 0) {
            Favorite favorite = new Favorite();
            favorite.setUserId(userId);
            favorite.setJdId(jdId);
            favoriteMapper.insert(favorite);
        }
    }

    public void remove(Long userId, Long jdId) {
        favoriteMapper.delete(new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getUserId, userId).eq(Favorite::getJdId, jdId));
    }

    public PageResult<JdInfo> list(Long userId, long pageNum, long pageSize) {
        Page<Favorite> page = favoriteMapper.selectPage(new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<Favorite>().eq(Favorite::getUserId, userId)
                        .orderByDesc(Favorite::getCreateTime));
        List<Long> jdIds = page.getRecords().stream().map(Favorite::getJdId).toList();
        List<JdInfo> jds = jdIds.isEmpty() ? List.of() : jdInfoMapper.selectBatchIds(jdIds);
        return PageResult.of(jds, page.getTotal(), pageNum, pageSize);
    }

    public boolean isFavorite(Long userId, Long jdId) {
        Long count = favoriteMapper.selectCount(new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getUserId, userId).eq(Favorite::getJdId, jdId));
        return count != null && count > 0;
    }
}
