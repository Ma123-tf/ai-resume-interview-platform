package com.ai.resume.common;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.Data;

import java.util.List;

/**
 * 统一分页返回结构
 */
@Data
public class PageResult<T> {

    private List<T> list;
    private long total;
    private long pages;
    private long pageNum;
    private long pageSize;

    public static <T> PageResult<T> of(Page<T> page) {
        PageResult<T> r = new PageResult<>();
        r.setList(page.getRecords());
        r.setTotal(page.getTotal());
        r.setPages(page.getPages());
        r.setPageNum(page.getCurrent());
        r.setPageSize(page.getSize());
        return r;
    }

    public static <T> PageResult<T> of(List<T> list, long total, long pageNum, long pageSize) {
        PageResult<T> r = new PageResult<>();
        r.setList(list);
        r.setTotal(total);
        r.setPages(pageSize == 0 ? 0 : (total + pageSize - 1) / pageSize);
        r.setPageNum(pageNum);
        r.setPageSize(pageSize);
        return r;
    }
}
