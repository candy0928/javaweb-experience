package com.bjfu.senzhi.dto;

/**
 * 统一分页参数（全组共用，禁止各模块自定义 pageNum/pageSize 的语义）。
 *
 * <p>约定（与 docs/05-接口契约 一致）：
 * pageNum 从 1 开始；pageSize 只允许 10/20/50/100，其它值一律纠正为 10。</p>
 */
public class PageQuery {

    private int pageNum = 1;
    private int pageSize = 10;

    public PageQuery() {
    }

    public PageQuery(int pageNum, int pageSize) {
        setPageNum(pageNum);
        setPageSize(pageSize);
    }

    public int getPageNum() {
        return pageNum;
    }

    public void setPageNum(int pageNum) {
        this.pageNum = (pageNum < 1) ? 1 : pageNum;
    }

    public int getPageSize() {
        return pageSize;
    }

    /** 白名单校验：只接受 10/20/50/100，防止有人传 pageSize=100000 拖垮库 */
    public void setPageSize(int pageSize) {
        if (pageSize == 20 || pageSize == 50 || pageSize == 100) {
            this.pageSize = pageSize;
        } else {
            this.pageSize = 10;
        }
    }

    /** MyBatis LIMIT 的偏移量 */
    public int getOffset() {
        return (pageNum - 1) * pageSize;
    }
}
