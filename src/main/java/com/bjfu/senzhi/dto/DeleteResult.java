package com.bjfu.senzhi.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * 批量删除的统一返回结构（全组共用）。
 *
 * <p>前端组件 {@code list-ui.js} 认这个形状：</p>
 * <pre>
 * {"code":0,"message":"ok","data":{
 *    "successCount": 2,
 *    "failList": [{"id":3,"reason":"已发布的帖子不能删除，请先下架"}]
 * }}
 * </pre>
 *
 * <p>硬规则：{@code successCount + failList.size() == 本次提交条数}，
 * 前端会校验这个等式，不满足会提示"删除结果数量不完整"。</p>
 */
public class DeleteResult {

    private int successCount;
    private List<Failure> failList = new ArrayList<Failure>();

    public DeleteResult() {
    }

    public static DeleteResult empty() {
        return new DeleteResult();
    }

    /** 记一条成功 */
    public DeleteResult ok() {
        this.successCount++;
        return this;
    }

    /** 记一条失败 */
    public DeleteResult fail(Long id, String reason) {
        this.failList.add(new Failure(id, reason));
        return this;
    }

    public int getSuccessCount() {
        return successCount;
    }

    public void setSuccessCount(int successCount) {
        this.successCount = successCount;
    }

    public List<Failure> getFailList() {
        return failList;
    }

    public void setFailList(List<Failure> failList) {
        this.failList = failList == null ? new ArrayList<Failure>() : failList;
    }

    /** 提交条数（前端用它校验） */
    public int getTotal() {
        return successCount + failList.size();
    }

    /** 单条失败原因 */
    public static class Failure {
        private Long id;
        private String reason;

        public Failure() {
        }

        public Failure(Long id, String reason) {
            this.id = id;
            this.reason = reason;
        }

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getReason() {
            return reason;
        }

        public void setReason(String reason) {
            this.reason = reason;
        }
    }
}
