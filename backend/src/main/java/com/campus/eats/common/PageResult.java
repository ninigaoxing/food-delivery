package com.campus.eats.common;

import java.util.List;

/**
 * 分页返回体（契约 §1.1）：{@code { list, total, pageNum, pageSize }}。
 *
 * @param <T> 列表元素类型
 */
public final class PageResult<T> {

    private final List<T> list;
    private final long total;
    private final int pageNum;
    private final int pageSize;

    public PageResult(List<T> list, long total, int pageNum, int pageSize) {
        this.list = list == null ? List.of() : list;
        this.total = total;
        this.pageNum = pageNum;
        this.pageSize = pageSize;
    }

    public static <T> PageResult<T> empty(int pageNum, int pageSize) {
        return new PageResult<>(List.of(), 0L, pageNum, pageSize);
    }

    public List<T> getList() {
        return list;
    }

    public long getTotal() {
        return total;
    }

    public int getPageNum() {
        return pageNum;
    }

    public int getPageSize() {
        return pageSize;
    }
}
