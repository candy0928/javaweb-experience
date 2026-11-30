package com.bjfu.senzhi.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 统一分页结果：{ total, pageNum, pageSize, list }
 *
 * <p>页面直接拿它渲染，接口层塞进 Result 的 data 里，两端结构完全一致。</p>
 */
public class PageResult<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    private long total;
    private int pageNum;
    private int pageSize;
    private List<T> list = new ArrayList<T>();

    public PageResult() {
    }

    public PageResult(long total, int pageNum, int pageSize, List<T> list) {
        this.total = total;
        this.pageNum = pageNum;
        this.pageSize = pageSize;
        this.list = (list == null) ? new ArrayList<T>() : list;
    }

    public static <T> PageResult<T> of(long total, PageQuery q, List<T> list) {
        return new PageResult<T>(total, q.getPageNum(), q.getPageSize(), list);
    }

    /** 总页数（向上取整），页面渲染“第 x / y 页”用 */
    public int getTotalPages() {
        if (pageSize <= 0) {
            return 0;
        }
        return (int) ((total + pageSize - 1) / pageSize);
    }

    public boolean isHasPrev() {
        return pageNum > 1;
    }

    public boolean isHasNext() {
        return pageNum < getTotalPages();
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public int getPageNum() {
        return pageNum;
    }

    public void setPageNum(int pageNum) {
        this.pageNum = pageNum;
    }

    public int getPageSize() {
        return pageSize;
    }

    public void setPageSize(int pageSize) {
        this.pageSize = pageSize;
    }

    public List<T> getList() {
        return list;
    }

    public void setList(List<T> list) {
        this.list = list;
    }
}
